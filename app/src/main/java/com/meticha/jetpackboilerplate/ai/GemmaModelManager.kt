package com.meticha.jetpackboilerplate.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

sealed class ModelState {
    data object NotLoaded : ModelState()
    data class Loading(val progress: Float = 0f) : ModelState()
    data object Ready : ModelState()
    data class Error(val message: String) : ModelState()
}

@Singleton
class GemmaModelManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _modelState = MutableStateFlow<ModelState>(ModelState.NotLoaded)
    val modelState: StateFlow<ModelState> = _modelState

    private var engine: Engine? = null

    val isReady: Boolean get() = _modelState.value is ModelState.Ready

    suspend fun loadModel() = withContext(Dispatchers.IO) {
        if (_modelState.value is ModelState.Ready) return@withContext

        _modelState.value = ModelState.Loading()

        try {
            val modelPath = getModelPath()
            if (!File(modelPath).exists()) {
                _modelState.value = ModelState.Error(
                    "Model file not found. Please download gemma-4-E2B-it-litert-lm " +
                    "from HuggingFace (litert-community) and place it in: $modelPath"
                )
                return@withContext
            }

            val config = EngineConfig(
                modelPath = modelPath,
                backend = Backend.GPU
            )

            engine = Engine(config).also { it.initialize() }
            _modelState.value = ModelState.Ready
        } catch (e: Exception) {
            _modelState.value = ModelState.Error("Failed to load model: ${e.message}")
        }
    }

    fun getEngine(): Engine? = engine

    fun release() {
        engine?.close()
        engine = null
        _modelState.value = ModelState.NotLoaded
    }

    private fun getModelPath(): String {
        val modelsDir = File(context.filesDir, "models")
        modelsDir.mkdirs()
        return File(modelsDir, "gemma-4-E2B-it-litert-lm").absolutePath
    }
}
