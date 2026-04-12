package com.meticha.jetpackboilerplate.feature.chat

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.ai.GemmaInferenceService
import com.meticha.jetpackboilerplate.ai.GemmaModelManager
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import com.meticha.jetpackboilerplate.voice.SpeechRecognizerManager
import com.meticha.jetpackboilerplate.voice.TextToSpeechManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val conversationId: Long? = null,
    val agent: AgentEntity? = null,
    val isGenerating: Boolean = false,
    val streamingResponse: String = "",
    val isVoiceMode: Boolean = false,
    val attachedImageUri: Uri? = null,
    val error: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ChatRepository,
    private val inferenceService: GemmaInferenceService,
    val modelManager: GemmaModelManager,
    val speechRecognizer: SpeechRecognizerManager,
    val ttsManager: TextToSpeechManager
) : ViewModel() {

    private val initialConversationId: Long? = savedStateHandle.get<Long>("conversationId")
    private val initialAgentId: Long? = savedStateHandle.get<Long>("agentId")

    private val _uiState = MutableStateFlow(ChatUiState(conversationId = initialConversationId))
    val uiState: StateFlow<ChatUiState> = _uiState

    val messages: StateFlow<List<MessageEntity>> = MutableStateFlow(emptyList<MessageEntity>())
        .also { flow ->
            viewModelScope.launch {
                _uiState.collect { state ->
                    state.conversationId?.let { id ->
                        repository.getMessages(id).collect { msgs ->
                            (flow as MutableStateFlow).value = msgs
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private var inferenceJob: Job? = null

    init {
        viewModelScope.launch { modelManager.loadModel() }
        ttsManager.initialize()

        viewModelScope.launch {
            speechRecognizer.finalResults.collect { text ->
                if (_uiState.value.isVoiceMode) sendMessage(text)
            }
        }

        // Load agent from either agentId (new chat) or existing conversation's agentId
        viewModelScope.launch {
            val agentId = initialAgentId ?: run {
                initialConversationId?.let { convId ->
                    repository.getConversationById(convId)?.agentId
                }
            }
            if (agentId != null) {
                val agent = repository.getAgentById(agentId)
                _uiState.value = _uiState.value.copy(agent = agent)
            }
        }
    }

    fun sendMessage(text: String, imageBitmap: Bitmap? = null) {
        if (text.isBlank() && imageBitmap == null) return

        viewModelScope.launch {
            var convId = _uiState.value.conversationId
            val agent = _uiState.value.agent

            if (convId == null) {
                // Create conversation linked to agent, then show greeting if present
                convId = repository.createConversation(text.take(50), agentId = agent?.id)
                _uiState.value = _uiState.value.copy(conversationId = convId)

                // Add agent greeting as first AI message
                val greeting = agent?.greeting
                if (!greeting.isNullOrBlank()) {
                    repository.addMessage(
                        conversationId = convId,
                        role = "AI",
                        content = greeting
                    )
                }
            }

            repository.addMessage(
                conversationId = convId,
                role = "USER",
                content = text,
                imageUri = _uiState.value.attachedImageUri?.toString()
            )

            _uiState.value = _uiState.value.copy(
                attachedImageUri = null,
                isGenerating = true,
                streamingResponse = "",
                error = null
            )

            val history = repository.getRecentMessages(convId)
                .reversed()
                .dropLast(1)
                .map { it.role to it.content }

            val responseBuilder = StringBuilder()
            inferenceJob = viewModelScope.launch {
                try {
                    val sentenceBuffer = StringBuilder()
                    inferenceService.generateResponse(
                        userMessage = text,
                        conversationHistory = history,
                        image = imageBitmap,
                        agentSystemPrompt = agent?.systemPrompt
                            ?: "You are a helpful university tutor.",
                        style = agent?.style ?: "socratic"
                    ).collect { token ->
                        responseBuilder.append(token)
                        _uiState.value = _uiState.value.copy(
                            streamingResponse = responseBuilder.toString()
                        )

                        // Stream TTS: speak complete sentences as they arrive
                        if (_uiState.value.isVoiceMode) {
                            sentenceBuffer.append(token)
                            val text = sentenceBuffer.toString()
                            val lastSentenceEnd = text.lastIndexOfAny(charArrayOf('.', '?', '!', '\n'))
                            if (lastSentenceEnd >= 0) {
                                val toSpeak = text.substring(0, lastSentenceEnd + 1)
                                ttsManager.speak(toSpeak)
                                sentenceBuffer.clear()
                                sentenceBuffer.append(text.substring(lastSentenceEnd + 1))
                            }
                        }
                    }

                    // Speak any remaining text
                    if (_uiState.value.isVoiceMode) {
                        val remaining = sentenceBuffer.toString().trim()
                        if (remaining.isNotEmpty()) ttsManager.speak(remaining)
                    }

                    val fullResponse = responseBuilder.toString()
                    repository.addMessage(conversationId = convId, role = "AI", content = fullResponse)

                    _uiState.value = _uiState.value.copy(isGenerating = false, streamingResponse = "")

                    if (_uiState.value.isVoiceMode) {
                        speechRecognizer.startListening()
                    }
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        error = e.message ?: "Inference failed"
                    )
                }
            }
        }
    }

    fun setConversationId(id: Long) {
        if (_uiState.value.conversationId != id) {
            _uiState.value = _uiState.value.copy(conversationId = id)
            // Load agent from conversation
            viewModelScope.launch {
                val agentId = repository.getConversationById(id)?.agentId
                if (agentId != null) {
                    val agent = repository.getAgentById(agentId)
                    _uiState.value = _uiState.value.copy(agent = agent)
                }
            }
        }
    }

    fun attachImage(uri: Uri) {
        _uiState.value = _uiState.value.copy(attachedImageUri = uri)
    }

    fun removeAttachedImage() {
        _uiState.value = _uiState.value.copy(attachedImageUri = null)
    }

    fun toggleVoiceMode() {
        val isVoice = !_uiState.value.isVoiceMode
        _uiState.value = _uiState.value.copy(isVoiceMode = isVoice)
        if (isVoice) speechRecognizer.startListening()
        else { speechRecognizer.stopListening(); ttsManager.stop() }
    }

    fun dismissError() { _uiState.value = _uiState.value.copy(error = null) }

    override fun onCleared() {
        inferenceJob?.cancel()
        speechRecognizer.release()
        ttsManager.release()
        super.onCleared()
    }
}
