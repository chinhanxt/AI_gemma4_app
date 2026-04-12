package com.meticha.jetpackboilerplate.data.repository

import com.meticha.jetpackboilerplate.data.local.dao.AgentDao
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class ChatRepositoryTest {

    private lateinit var repository: ChatRepository
    private val conversationDao: ConversationDao = mock()
    private val messageDao: MessageDao = mock()
    private val agentDao: AgentDao = mock()

    @Before
    fun setup() {
        repository = ChatRepository(conversationDao, messageDao, agentDao)
    }

    @Test
    fun `createConversation inserts and returns id`() = runTest {
        whenever(conversationDao.insert(any())).thenReturn(42L)
        val id = repository.createConversation("Test Chat")
        assertEquals(42L, id)
    }

    @Test
    fun `addMessage inserts message and updates conversation`() = runTest {
        whenever(messageDao.insert(any())).thenReturn(1L)
        val conversation = ConversationEntity(id = 1, title = "Test")
        whenever(conversationDao.getConversationById(1L)).thenReturn(conversation)
        repository.addMessage(conversationId = 1L, role = "USER", content = "Hello")
        verify(messageDao).insert(any())
        verify(conversationDao).update(any())
    }

    @Test
    fun `getMessages returns flow from dao`() = runTest {
        val messages = listOf(
            MessageEntity(id = 1, conversationId = 1, role = "USER", content = "Hi"),
            MessageEntity(id = 2, conversationId = 1, role = "AI", content = "Hello!")
        )
        whenever(messageDao.getMessagesForConversation(1L)).thenReturn(flowOf(messages))
        val result = repository.getMessages(1L).first()
        assertEquals(2, result.size)
        assertEquals("Hi", result[0].content)
    }
}
