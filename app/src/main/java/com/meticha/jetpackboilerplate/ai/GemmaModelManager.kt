package com.meticha.jetpackboilerplate.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

sealed class ModelState {
    data object NotLoaded : ModelState()
    data class Scanning(val message: String = "Scanning device for model...") : ModelState()
    data class Downloading(val progress: Float = 0f, val downloadedMB: Long = 0, val totalMB: Long = 0) : ModelState()
    data class Loading(val progress: Float = 0f) : ModelState()
    data object Ready : ModelState()
    data class Error(val message: String) : ModelState()
}

@Singleton
class GemmaModelManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val MODEL_FILENAME = "gemma-4-E2B-it.litertlm"
        private const val MODEL_DOWNLOAD_URL =
            "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"
        private const val MIN_MODEL_SIZE_BYTES = 500_000_000L
        private const val MAX_REDIRECTS = 5
    }

    private val _modelState = MutableStateFlow<ModelState>(ModelState.NotLoaded)
    val modelState: StateFlow<ModelState> = _modelState

    private var engine: Engine? = null

    val isReady: Boolean get() = _modelState.value is ModelState.Ready

    suspend fun loadModel() = withContext(Dispatchers.IO) {
        // Skip if already in progress or ready
        val currentState = _modelState.value
        if (currentState is ModelState.Ready ||
            currentState is ModelState.Downloading ||
            currentState is ModelState.Loading ||
            currentState is ModelState.Scanning) return@withContext

        try {
            // Step 1: Scan for existing model
            _modelState.value = ModelState.Scanning("Scanning device for model...")
            println("GemmaModelManager: Starting model scan...")
            var modelFile = findModelOnDevice()

            if (modelFile != null) {
                println("GemmaModelManager: Found model at: ${modelFile.absolutePath}")
            } else {
                // Step 2: Download if not found
                println("GemmaModelManager: Model not found, starting download...")
                _modelState.value = ModelState.Downloading(0f, 0, 2580)
                modelFile = downloadModel()
            }

            if (modelFile == null || !modelFile.exists()) {
                // Don't overwrite a more specific error from downloadModel
                if (_modelState.value !is ModelState.Error) {
                    _modelState.value = ModelState.Error("Failed to obtain model file")
                }
                return@withContext
            }

            // Step 3: Check available RAM
            val availMB = getAvailableMemoryMB()
            println("GemmaModelManager: Available RAM: ${availMB}MB")

            if (availMB < 1500) {
                _modelState.value = ModelState.Error(
                    "Not enough RAM (${availMB}MB free, need ~2GB). " +
                    "Close other apps and try again."
                )
                return@withContext
            }

            // Step 4: Load model into engine — try GPU first, fall back to CPU
            _modelState.value = ModelState.Loading()
            println("GemmaModelManager: Loading model from: ${modelFile.absolutePath}")

            engine = tryLoadEngine(modelFile.absolutePath)

            if (engine != null) {
                _modelState.value = ModelState.Ready
                println("GemmaModelManager: Model loaded successfully!")
            } else {
                _modelState.value = ModelState.Error(
                    "Failed to initialize model engine. Device may not have enough memory."
                )
            }
        } catch (e: Exception) {
            println("GemmaModelManager: ERROR: ${e.message}")
            e.printStackTrace()
            _modelState.value = ModelState.Error("Failed to load model: ${e.message}")
        }
    }

    fun getEngine(): Engine? = engine

    fun release() {
        engine?.close()
        engine = null
        _modelState.value = ModelState.NotLoaded
    }

    private fun findModelOnDevice(): File? {
        val searchLocations = buildList {
            // App internal storage
            add(File(context.filesDir, "models/$MODEL_FILENAME"))
            // App external files
            context.getExternalFilesDir(null)?.let {
                add(File(it, "models/$MODEL_FILENAME"))
                add(File(it, MODEL_FILENAME))
            }
            // Downloads folder
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            add(File(downloads, MODEL_FILENAME))
            add(File(downloads, "gemma-4-E2B-it-litert-lm")) // old name variant
            add(File("/sdcard/Download/$MODEL_FILENAME"))
            add(File("/sdcard/$MODEL_FILENAME"))
            add(File("/storage/emulated/0/Download/$MODEL_FILENAME"))
        }

        for (location in searchLocations) {
            _modelState.value = ModelState.Scanning("Checking: ${location.name}...")
            println("GemmaModelManager: Scanning: ${location.absolutePath} exists=${location.exists()} size=${if (location.exists()) location.length() else 0}")
            if (location.exists() && location.length() > MIN_MODEL_SIZE_BYTES) {
                println("GemmaModelManager: Found valid model: ${location.absolutePath} (${location.length() / 1_000_000}MB)")
                val internalPath = getInternalModelPath()
                if (location.absolutePath != internalPath.absolutePath) {
                    _modelState.value = ModelState.Scanning("Copying model to app storage...")
                    location.copyTo(internalPath, overwrite = true)
                    return internalPath
                }
                return location
            }
        }

        // Scan Downloads for any gemma file
        try {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (downloads.exists()) {
                println("GemmaModelManager: Scanning Downloads folder: ${downloads.absolutePath}")
                downloads.listFiles()?.forEach { file ->
                    println("GemmaModelManager:   File: ${file.name} (${file.length() / 1_000_000}MB)")
                    if (file.name.contains("gemma", ignoreCase = true) &&
                        file.length() > MIN_MODEL_SIZE_BYTES) {
                        val internalPath = getInternalModelPath()
                        _modelState.value = ModelState.Scanning("Copying model to app storage...")
                        file.copyTo(internalPath, overwrite = true)
                        return internalPath
                    }
                }
            }
        } catch (e: Exception) {
            println("GemmaModelManager: Error scanning Downloads: ${e.message}")
        }

        return null
    }

    private fun downloadModel(): File? {
        val outputFile = getInternalModelPath()
        val tempFile = File(outputFile.parent, "${outputFile.name}.tmp")

        try {
            println("GemmaModelManager: Downloading from $MODEL_DOWNLOAD_URL")

            // Follow redirects manually (HuggingFace uses 302 redirects)
            var currentUrl = MODEL_DOWNLOAD_URL
            var connection: HttpURLConnection? = null
            var redirectCount = 0

            while (redirectCount < MAX_REDIRECTS) {
                println("GemmaModelManager: Connecting to: $currentUrl")
                val url = URL(currentUrl)
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "AI-Tutor-Android/1.0")
                connection.connectTimeout = 30_000
                connection.readTimeout = 60_000
                connection.instanceFollowRedirects = false // Handle manually

                val responseCode = connection.responseCode
                println("GemmaModelManager: HTTP response: $responseCode")

                if (responseCode in 300..399) {
                    val redirectUrl = connection.getHeaderField("Location")
                    println("GemmaModelManager: Redirect to: $redirectUrl")
                    connection.disconnect()
                    if (redirectUrl == null) {
                        _modelState.value = ModelState.Error("Download redirect with no location")
                        return null
                    }
                    currentUrl = redirectUrl
                    redirectCount++
                    continue
                }

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    println("GemmaModelManager: Download failed HTTP $responseCode")
                    _modelState.value = ModelState.Error(
                        "Download failed (HTTP $responseCode). Check internet connection."
                    )
                    connection.disconnect()
                    return null
                }

                // Success - start downloading
                break
            }

            if (connection == null) {
                _modelState.value = ModelState.Error("Too many redirects")
                return null
            }

            val totalBytes = connection.contentLengthLong
            val totalMB = if (totalBytes > 0) totalBytes / 1_000_000 else 2580L
            println("GemmaModelManager: Starting download: ${totalMB}MB")

            connection.inputStream.buffered(65536).use { input ->
                tempFile.outputStream().buffered(65536).use { output ->
                    val buffer = ByteArray(65536)
                    var bytesRead: Int
                    var totalRead = 0L
                    var lastReportedMB = -1L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead

                        // Only update UI every 1MB to avoid jank
                        val downloadedMB = totalRead / 1_000_000
                        if (downloadedMB > lastReportedMB) {
                            lastReportedMB = downloadedMB
                            val progress = if (totalBytes > 0) totalRead.toFloat() / totalBytes else 0f
                            _modelState.value = ModelState.Downloading(
                                progress = progress,
                                downloadedMB = downloadedMB,
                                totalMB = totalMB
                            )
                        }
                    }
                }
            }

            connection.disconnect()
            println("GemmaModelManager: Download complete. File size: ${tempFile.length() / 1_000_000}MB")

            if (tempFile.length() > MIN_MODEL_SIZE_BYTES) {
                tempFile.renameTo(outputFile)
                println("GemmaModelManager: Model saved to: ${outputFile.absolutePath}")
                return outputFile
            } else {
                println("GemmaModelManager: Downloaded file too small: ${tempFile.length()}")
                tempFile.delete()
                _modelState.value = ModelState.Error(
                    "Downloaded file too small (${tempFile.length() / 1_000_000}MB). May be corrupted."
                )
                return null
            }
        } catch (e: Exception) {
            tempFile.delete()
            println("GemmaModelManager: Download exception: ${e.javaClass.simpleName}: ${e.message}")
            e.printStackTrace()
            _modelState.value = ModelState.Error("Download failed: ${e.message}")
            return null
        }
    }

    private fun getAvailableMemoryMB(): Long {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        return memInfo.availMem / 1_000_000
    }

    private fun tryLoadEngine(modelPath: String): Engine? {
        // Try GPU first
        try {
            println("GemmaModelManager: Trying GPU backend...")
            val gpuConfig = EngineConfig(modelPath = modelPath, backend = Backend.GPU)
            val gpuEngine = Engine(gpuConfig)
            gpuEngine.initialize()
            println("GemmaModelManager: GPU backend initialized successfully")
            return gpuEngine
        } catch (e: Exception) {
            println("GemmaModelManager: GPU failed: ${e.message}, trying CPU...")
        }

        // Fall back to CPU
        try {
            println("GemmaModelManager: Trying CPU backend...")
            val cpuConfig = EngineConfig(modelPath = modelPath, backend = Backend.CPU)
            val cpuEngine = Engine(cpuConfig)
            cpuEngine.initialize()
            println("GemmaModelManager: CPU backend initialized successfully")
            return cpuEngine
        } catch (e: Exception) {
            println("GemmaModelManager: CPU also failed: ${e.message}")
        }

        return null
    }

    private fun getInternalModelPath(): File {
        val modelsDir = File(context.filesDir, "models")
        modelsDir.mkdirs()
        return File(modelsDir, MODEL_FILENAME)
    }
}
