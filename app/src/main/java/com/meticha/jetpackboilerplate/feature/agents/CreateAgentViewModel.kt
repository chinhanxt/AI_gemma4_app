package com.meticha.jetpackboilerplate.feature.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateAgentUiState(
    val name: String = "",
    val icon: String = "School",
    val color: Long? = null,
    val style: String = "socratic",
    val isAdvancedMode: Boolean = false,
    // Simple mode fields
    val expertise: String = "",
    val language: String = "English",
    val extraInstructions: String = "",
    // Advanced mode field
    val systemPrompt: String = "",
    val greeting: String = "",
    val isSaving: Boolean = false,
    val savedAgentId: Long? = null,
    val error: String? = null
) {
    val generatedSystemPrompt: String
        get() = buildString {
            if (expertise.isNotBlank()) append("You are an expert tutor in $expertise. ")
            append("Respond in $language. ")
            if (extraInstructions.isNotBlank()) append(extraInstructions)
        }.trim()

    val effectiveSystemPrompt: String
        get() = if (isAdvancedMode) systemPrompt else generatedSystemPrompt

    val canCreate: Boolean
        get() = name.isNotBlank() && effectiveSystemPrompt.isNotBlank()
}

@HiltViewModel
class CreateAgentViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateAgentUiState())
    val uiState: StateFlow<CreateAgentUiState> = _uiState

    fun setName(value: String) { _uiState.value = _uiState.value.copy(name = value) }
    fun setIcon(value: String) { _uiState.value = _uiState.value.copy(icon = value) }
    fun setColor(value: Long?) { _uiState.value = _uiState.value.copy(color = value) }
    fun setStyle(value: String) { _uiState.value = _uiState.value.copy(style = value) }
    fun setAdvancedMode(value: Boolean) { _uiState.value = _uiState.value.copy(isAdvancedMode = value) }
    fun setExpertise(value: String) { _uiState.value = _uiState.value.copy(expertise = value) }
    fun setLanguage(value: String) { _uiState.value = _uiState.value.copy(language = value) }
    fun setExtraInstructions(value: String) { _uiState.value = _uiState.value.copy(extraInstructions = value) }
    fun setSystemPrompt(value: String) { _uiState.value = _uiState.value.copy(systemPrompt = value) }
    fun setGreeting(value: String) { _uiState.value = _uiState.value.copy(greeting = value) }
    fun dismissError() { _uiState.value = _uiState.value.copy(error = null) }

    fun createAgent() {
        val state = _uiState.value
        if (!state.canCreate) return

        _uiState.value = state.copy(isSaving = true)
        viewModelScope.launch {
            try {
                val id = repository.createAgent(
                    name = state.name.trim(),
                    icon = state.icon,
                    color = state.color,
                    systemPrompt = state.effectiveSystemPrompt,
                    greeting = state.greeting.trim().ifBlank { null },
                    style = state.style
                )
                _uiState.value = _uiState.value.copy(isSaving = false, savedAgentId = id)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = e.message ?: "Failed to create agent"
                )
            }
        }
    }
}
