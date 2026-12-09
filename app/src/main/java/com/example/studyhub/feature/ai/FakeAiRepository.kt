package com.example.studyhub.feature.ai

import com.example.studyhub.core.data.SampleData
import com.example.studyhub.core.model.AiChat
import com.example.studyhub.core.model.AiMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Fake AI: trả lời mẫu, không gọi Gemini. */
class FakeAiRepository : AiRepository {

    private val sessions = MutableStateFlow(SampleData.aiChats)
    private val messages = MutableStateFlow(SampleData.aiMessages)

    override fun observeSessions(): Flow<List<AiChat>> = sessions

    override fun observeMessages(chatId: String): Flow<List<AiMessage>> =
        messages.map { list -> list.filter { it.chatId == chatId } }

    override suspend fun createSession(documentId: String, title: String): Result<AiChat> {
        val session = AiChat(
            id = "ac${System.currentTimeMillis()}",
            ownerId = SampleData.CURRENT_USER_ID,
            documentId = documentId,
            title = title,
            createdAt = System.currentTimeMillis(),
        )
        sessions.update { it + session }
        return Result.success(session)
    }

    override suspend fun ask(chatId: String, prompt: String): Result<AiMessage> {
        if (prompt.isBlank()) return Result.failure(IllegalArgumentException("Câu hỏi trống"))
        val now = System.currentTimeMillis()
        messages.update {
            it + AiMessage("am$now", chatId, AiMessage.ROLE_USER, prompt, now)
        }
        delay(600)
        val reply = AiMessage(
            id = "am${now + 1}",
            chatId = chatId,
            role = AiMessage.ROLE_MODEL,
            content = "[Câu trả lời mẫu từ AI] Bạn vừa hỏi: \"$prompt\". " +
                "Thành viên ai sẽ nối Firebase AI Logic (Gemini) tại đây.",
            createdAt = System.currentTimeMillis(),
        )
        messages.update { it + reply }
        return Result.success(reply)
    }
}