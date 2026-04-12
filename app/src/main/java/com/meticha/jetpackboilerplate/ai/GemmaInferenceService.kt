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
        private const val MAX_CONTEXT_MESSAGES = 10

        private const val STYLE_SOCRATIC =
            "Guide the student with questions. Don't give direct answers immediately. " +
            "Ask clarifying questions to help them think through the problem."

        private const val STYLE_DIRECT =
            "Give clear, concise answers. Be straightforward and efficient."

        private const val STYLE_STEPBYSTEP =
            "Break down every answer into numbered steps. Show your reasoning at each step."

        private val FALLBACK_SYSTEM_PROMPT =
            "You are a helpful university tutor. Guide students to understanding through " +
            "the Socratic method. Ask clarifying questions before giving direct answers. " +
            "Break down complex topics step-by-step. Use examples and analogies relevant " +
            "to university coursework. When showing math, use LaTeX notation with \$ delimiters. " +
            "Be encouraging and patient."

        fun styleModifier(style: String): String = when (style) {
            "socratic" -> STYLE_SOCRATIC
            "direct" -> STYLE_DIRECT
            "stepbystep" -> STYLE_STEPBYSTEP
            else -> STYLE_SOCRATIC
        }
    }

    fun generateResponse(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>,
        image: Bitmap? = null,
        agentSystemPrompt: String = FALLBACK_SYSTEM_PROMPT,
        style: String = "socratic"
    ): Flow<String> = flow {
        val engine = modelManager.getEngine()
            ?: throw IllegalStateException("Model not loaded")

        val prompt = buildPrompt(userMessage, conversationHistory, agentSystemPrompt, style)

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
        conversationHistory: List<Pair<String, String>>,
        agentSystemPrompt: String,
        style: String
    ): String {
        val recentHistory = conversationHistory.takeLast(MAX_CONTEXT_MESSAGES)
        val modifier = styleModifier(style)

        return buildString {
            appendLine(agentSystemPrompt)
            appendLine()
            appendLine(modifier)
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
