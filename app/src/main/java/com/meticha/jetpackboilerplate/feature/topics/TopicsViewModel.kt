package com.meticha.jetpackboilerplate.feature.topics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.data.local.entity.TopicEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TopicsViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    val topics: StateFlow<List<TopicEntity>> = repository.getAllTopics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createTopic(name: String, icon: String? = null, color: Long? = null) {
        viewModelScope.launch { repository.createTopic(name, icon, color) }
    }

    fun deleteTopic(id: Long) {
        viewModelScope.launch { repository.deleteTopic(id) }
    }
}
