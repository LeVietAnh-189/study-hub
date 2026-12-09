package com.example.studyhub.feature.ai

import com.example.studyhub.core.model.AiChat
import com.example.studyhub.core.model.AiMessage
import kotlinx.coroutines.flow.Flow

/**
 * Hợp đồng feature ai (thành viên 4).
 * Impl thật: Firebase AI Logic (Gemini) — nạp nội dung tài liệu làm ngữ cảnh,
 * lịch sử chat lưu Firestore `aiChats/{chatId}` + `aiChats/{chatId}/messages/{msgId}`.
 */
interface AiRepository {
    fun observeSessions(): Flow<List<AiChat>>
    fun observeMessages(chatId: String): Flow<List<AiMessage>>

    suspend fun createSession(documentId: String, title: String): Result<AiChat>

    /** Gửi câu hỏi trên tài liệu của phiên chat, trả về tin nhắn trả lời của model. */
    suspend fun ask(chatId: String, prompt: String): Result<AiMessage>
}