package com.meticha.jetpackboilerplate.data.repository

import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.dao.TopicDao
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import com.meticha.jetpackboilerplate.data.local.entity.TopicEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val topicDao: TopicDao
) {
    fun getAllConversations(): Flow<List<ConversationEntity>> =
        conversationDao.getAllConversations()

    fun getConversationsByTopic(topicId: Long): Flow<List<ConversationEntity>> =
        conversationDao.getConversationsByTopic(topicId)

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.searchConversations(query)

    suspend fun getConversationById(id: Long): ConversationEntity? =
        conversationDao.getConversationById(id)

    suspend fun createConversation(title: String, topicId: Long? = null): Long {
        return conversationDao.insert(
            ConversationEntity(title = title, topicId = topicId)
        )
    }

    suspend fun updateConversation(conversation: ConversationEntity) =
        conversationDao.update(conversation)

    suspend fun deleteConversation(id: Long) =
        conversationDao.deleteById(id)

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

    fun getAllTopics(): Flow<List<TopicEntity>> = topicDao.getAllTopics()

    suspend fun createTopic(name: String, icon: String? = null, color: Long? = null): Long =
        topicDao.insert(TopicEntity(name = name, icon = icon, color = color))

    suspend fun updateTopic(topic: TopicEntity) = topicDao.update(topic)

    suspend fun deleteTopic(id: Long) = topicDao.deleteById(id)
}
