package com.meticha.jetpackboilerplate.ai

import android.content.Context
import android.os.Environment
import android.util.Log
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
        private const val TAG = "GemmaModelManager"
        private const val MODEL_FILENAME = "gemma-4-E2B-it-litert-lm"
        private const val MODEL_DOWNLOAD_URL =
            "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it-litert-lm"
        private const val MIN_MODEL_SIZE_BYTES = 500_000_000L // 500MB minimum to be a valid model
    }

    private val _modelState = MutableStateFlow<ModelState>(ModelState.NotLoaded)
    val modelState: StateFlow<ModelState> = _modelState

    private var engine: Engine? = null

    val isReady: Boolean get() = _modelState.value is ModelState.Ready

    suspend fun loadModel() = withContext(Dispatchers.IO) {
        if (_modelState.value is ModelState.Ready) return@withContext

        try {
            // Step 1: Scan for existing model
            _modelState.value = ModelState.Scanning("Scanning device for model...")
            var modelFile = findModelOnDevice()

            if (modelFile != null) {
                Log.i(TAG, "Found model at: ${modelFile.absolutePath}")
            } else {
                // Step 2: Download if not found
                Log.i(TAG, "Model not found on device, downloading...")
                modelFile = downloadModel()
            }

            if (modelFile == null || !modelFile.exists()) {
                _modelState.value = ModelState.Error("Failed to obtain model file")
                return@withContext
            }

            // Step 3: Load model into engine
            _modelState.value = ModelState.Loading()
            Log.i(TAG, "Loading model from: ${modelFile.absolutePath}")

            val config = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = Backend.GPU
            )

            engine = Engine(config).also { it.initialize() }
            _modelState.value = ModelState.Ready
            Log.i(TAG, "Model loaded successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load model", e)
            _modelState.value = ModelState.Error("Failed to load model: ${e.message}")
        }
    }

    fun getEngine(): Engine? = engine

    fun release() {
        engine?.close()
        engine = null
        _modelState.value = ModelState.NotLoaded
    }

    /**
     * Scan common locations on device for the model file.
     */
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
            add(File(downloads, "$MODEL_FILENAME.litertlm"))
            // Common locations
            add(File("/sdcard/Download/$MODEL_FILENAME"))
            add(File("/sdcard/$MODEL_FILENAME"))
            add(File("/storage/emulated/0/Download/$MODEL_FILENAME"))
        }

        for (location in searchLocations) {
            _modelState.value = ModelState.Scanning("Checking: ${location.parent}...")
            Log.d(TAG, "Scanning: ${location.absolutePath}")
            if (location.exists() && location.length() > MIN_MODEL_SIZE_BYTES) {
                Log.i(TAG, "Found valid model at: ${location.absolutePath} (${location.length() / 1_000_000}MB)")
                // Copy to internal storage if not already there
                val internalPath = getInternalModelPath()
                if (location.absolutePath != internalPath.absolutePath) {
                    _modelState.value = ModelState.Scanning("Copying model to app storage...")
                    location.copyTo(internalPath, overwrite = true)
                    return internalPath
                }
                return location
            }
        }

        // Also scan Downloads recursively for any file containing the model name
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (downloads.exists()) {
            downloads.listFiles()?.forEach { file ->
                if (file.name.contains("gemma") && file.name.contains("E2B") &&
                    file.length() > MIN_MODEL_SIZE_BYTES) {
                    Log.i(TAG, "Found likely model: ${file.absolutePath} (${file.length() / 1_000_000}MB)")
                    val internalPath = getInternalModelPath()
                    _modelState.value = ModelState.Scanning("Copying model to app storage...")
                    file.copyTo(internalPath, overwrite = true)
                    return internalPath
                }
            }
        }

        return null
    }

    /**
     * Download model from HuggingFace with progress tracking.
     */
    private fun downloadModel(): File? {
        val outputFile = getInternalModelPath()
        val tempFile = File(outputFile.parent, "${outputFile.name}.tmp")

        try {
            val url = URL(MODEL_DOWNLOAD_URL)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "AI-Tutor-Android/1.0")
            connection.connectTimeout = 30_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.connect()

            // Handle redirects (HuggingFace uses them)
            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "Download failed with HTTP $responseCode")
                _modelState.value = ModelState.Error(
                    "Download failed (HTTP $responseCode). Check your internet connection."
                )
                return null
            }

            val totalBytes = connection.contentLengthLong
            val totalMB = if (totalBytes > 0) totalBytes / 1_000_000 else 2580L
            Log.i(TAG, "Downloading model: ${totalMB}MB")

            connection.inputStream.buffered().use { input ->
                tempFile.outputStream().buffered().use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var totalRead = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead

                        val progress = if (totalBytes > 0) totalRead.toFloat() / totalBytes else 0f
                        val downloadedMB = totalRead / 1_000_000
                        _modelState.value = ModelState.Downloading(
                            progress = progress,
                            downloadedMB = downloadedMB,
                            totalMB = totalMB
                        )
                    }
                }
            }

            // Rename temp to final
            if (tempFile.length() > MIN_MODEL_SIZE_BYTES) {
                tempFile.renameTo(outputFile)
                Log.i(TAG, "Download complete: ${outputFile.absolutePath}")
                return outputFile
            } else {
                tempFile.delete()
                _modelState.value = ModelState.Error("Downloaded file too small, may be corrupted")
                return null
            }
        } catch (e: Exception) {
            tempFile.delete()
            Log.e(TAG, "Download failed", e)
            _modelState.value = ModelState.Error("Download failed: ${e.message}")
            return null
        }
    }

    private fun getInternalModelPath(): File {
        val modelsDir = File(context.filesDir, "models")
        modelsDir.mkdirs()
        return File(modelsDir, MODEL_FILENAME)
    }
}
