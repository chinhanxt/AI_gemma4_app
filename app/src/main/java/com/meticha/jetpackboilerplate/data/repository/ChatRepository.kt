package com.meticha.jetpackboilerplate.data.repository

import com.meticha.jetpackboilerplate.data.local.dao.AgentDao
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val agentDao: AgentDao
) {
    // --- Conversations ---

    fun getAllConversations(): Flow<List<ConversationEntity>> =
        conversationDao.getAllConversations()

    fun getConversationsByAgent(agentId: Long): Flow<List<ConversationEntity>> =
        conversationDao.getConversationsByAgent(agentId)

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.searchConversations(query)

    suspend fun getConversationById(id: Long): ConversationEntity? =
        conversationDao.getConversationById(id)

    suspend fun createConversation(title: String, agentId: Long? = null): Long =
        conversationDao.insert(ConversationEntity(title = title, agentId = agentId))

    suspend fun updateConversation(conversation: ConversationEntity) =
        conversationDao.update(conversation)

    suspend fun deleteConversation(id: Long) =
        conversationDao.deleteById(id)

    // --- Messages ---

    fun getMessages(conversationId: Long): Flow<List<MessageEntity>> =
        messageDao.getMessagesForConversation(conversationId)

    suspend fun getRecentMessages(conversationId: Long, limit: Int = 10): List<MessageEntity> =
        messageDao.getRecentMessages(conversationId, limit)

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        imageUri: String? = null
    ): Long {
        val messageId = messageDao.insert(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                imageUri = imageUri
            )
        )
        val conversation = conversationDao.getConversationById(conversationId)
        if (conversation != null) {
            conversationDao.update(
                conversation.copy(
                    updatedAt = System.currentTimeMillis(),
                    summary = if (conversation.summary == null && role == "USER") {
                        content.take(100)
                    } else {
                        conversation.summary
                    }
                )
            )
        }
        return messageId
    }

    // --- Agents ---

    fun getAllAgents(): Flow<List<AgentEntity>> = agentDao.getAllAgents()

    suspend fun getAgentById(id: Long): AgentEntity? = agentDao.getAgentById(id)

    suspend fun createAgent(
        name: String,
        icon: String? = null,
        color: Long? = null,
        systemPrompt: String,
        greeting: String? = null,
        style: String = "socratic"
    ): Long = agentDao.insert(
        AgentEntity(
            name = name,
            icon = icon,
            color = color,
            systemPrompt = systemPrompt,
            greeting = greeting,
            style = style,
            isPreset = false
        )
    )

    suspend fun updateAgent(agent: AgentEntity) = agentDao.update(agent)

    suspend fun deleteAgent(id: Long) = agentDao.deleteById(id)
}
