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
    val editingAgentId: Long? = null,
    val name: String = "",
    val icon: String = "School",
    val color: Long? = null,
    val style: String = "socratic",
    val isAdvancedMode: Boolean = false,
    // Simple mode fields
    val expertise: String = "",
    val language: String = "Vietnamese",
    val extraInstructions: String = "",
    // Advanced mode field
    val systemPrompt: String = "",
    val greeting: String = "",
    val isSaving: Boolean = false,
    val savedAgentId: Long? = null,
    val error: String? = null
) {
    val isEditMode: Boolean get() = editingAgentId != null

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

    fun loadAgent(agentId: Long) {
        viewModelScope.launch {
            val agent = repository.getAgentById(agentId) ?: return@launch
            _uiState.value = _uiState.value.copy(
                editingAgentId = agentId,
                name = agent.name,
                icon = agent.icon ?: "School",
                color = agent.color,
                style = agent.style ?: "socratic",
                isAdvancedMode = true,
                systemPrompt = agent.systemPrompt,
                greeting = agent.greeting ?: ""
            )
        }
    }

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
                if (state.isEditMode) {
                    val existing = repository.getAgentById(state.editingAgentId!!) ?: throw Exception("Không tìm thấy gia sư")
                    repository.updateAgent(
                        existing.copy(
                            name = state.name.trim(),
                            icon = state.icon,
                            color = state.color,
                            systemPrompt = state.effectiveSystemPrompt,
                            greeting = state.greeting.trim().ifBlank { null },
                            style = state.style
                        )
                    )
                    _uiState.value = _uiState.value.copy(isSaving = false, savedAgentId = state.editingAgentId)
                } else {
                    val id = repository.createAgent(
                        name = state.name.trim(),
                        icon = state.icon,
                        color = state.color,
                        systemPrompt = state.effectiveSystemPrompt,
                        greeting = state.greeting.trim().ifBlank { null },
                        style = state.style
                    )
                    _uiState.value = _uiState.value.copy(isSaving = false, savedAgentId = id)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = e.message ?: "Không thể lưu gia sư"
                )
            }
        }
    }
}
