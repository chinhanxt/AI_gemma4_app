package com.meticha.jetpackboilerplate.feature.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AgentsUiState(
    val presetAgents: List<AgentEntity> = emptyList(),
    val myAgents: List<AgentEntity> = emptyList()
)

@HiltViewModel
class AgentsViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    val uiState: StateFlow<AgentsUiState> = repository.getAllAgents()
        .map { agents ->
            AgentsUiState(
                presetAgents = agents.filter { it.isPreset },
                myAgents = agents.filter { !it.isPreset }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AgentsUiState())

    fun deleteAgent(id: Long) {
        viewModelScope.launch { repository.deleteAgent(id) }
    }
}
