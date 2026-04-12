package com.meticha.jetpackboilerplate.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed class TtsState {
    data object Idle : TtsState()
    data object Speaking : TtsState()
    data object Initializing : TtsState()
    data class Error(val message: String) : TtsState()
}

@Singleton
class TextToSpeechManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var tts: TextToSpeech? = null

    private val _state = MutableStateFlow<TtsState>(TtsState.Idle)
    val state: StateFlow<TtsState> = _state

    private var isInitialized = false

    fun initialize() {
        if (isInitialized) return
        _state.value = TtsState.Initializing

        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = TtsState.Speaking
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = TtsState.Idle
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = TtsState.Error("TTS error")
                    }
                })
                isInitialized = true
                _state.value = TtsState.Idle
            } else {
                _state.value = TtsState.Error("TTS initialization failed")
            }
        }
    }

    fun speak(text: String) {
        if (!isInitialized) return
        val cleanText = text
            .replace(Regex("\\$\\$.*?\\$\\$", RegexOption.DOT_MATCHES_ALL), " math expression ")
            .replace(Regex("\\$.*?\\$"), " math expression ")
            .replace(Regex("\\\\\\[.*?\\\\]", RegexOption.DOT_MATCHES_ALL), " math expression ")
        tts?.speak(cleanText, TextToSpeech.QUEUE_ADD, null, "utterance_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
        _state.value = TtsState.Idle
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        _state.value = TtsState.Idle
    }
}
