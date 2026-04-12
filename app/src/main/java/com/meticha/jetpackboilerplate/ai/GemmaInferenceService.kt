package com.meticha.jetpackboilerplate.ai

import android.graphics.Bitmap
import com.google.ai.edge.litertlm.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GemmaInferenceService @Inject constructor(
    private val modelManager: GemmaModelManager
) {
    companion object {
        private const val SYSTEM_PROMPT = """You are a helpful university tutor. Your role is to:
- Guide students to understanding through the Socratic method
- Ask clarifying questions before giving direct answers
- Break down complex topics step-by-step
- Use examples and analogies relevant to university coursework
- When showing math, use LaTeX notation with $ delimiters
- Be encouraging and patient"""

        private const val MAX_CONTEXT_MESSAGES = 10
    }

    fun generateResponse(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>,
        image: Bitmap? = null
    ): Flow<String> = flow {
        val engine = modelManager.getEngine()
            ?: throw IllegalStateException("Model not loaded")

        val prompt = buildPrompt(userMessage, conversationHistory)

        val fullPrompt = if (image != null) {
            "$prompt\n[An image was attached by the student]"
        } else {
            prompt
        }

        val message = Message.of(fullPrompt)

        engine.createConversation().use { conversation ->
            conversation.sendMessageAsync(message).collect { responseMessage ->
                val text = responseMessage.toString()
                emit(text)
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun buildPrompt(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>
    ): String {
        val recentHistory = conversationHistory.takeLast(MAX_CONTEXT_MESSAGES)

        return buildString {
            appendLine(SYSTEM_PROMPT)
            appendLine()
            for ((role, content) in recentHistory) {
                val label = if (role == "USER") "Student" else "Tutor"
                appendLine("$label: $content")
            }
            appendLine("Student: $userMessage")
            appendLine("Tutor:")
        }
    }
}
