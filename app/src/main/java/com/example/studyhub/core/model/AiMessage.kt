package com.example.studyhub.core.model

/**
 * Firestore: `aiChats/{chatId}/messages/{msgId}`
 * Trường: chatId, role ("user" | "model"), content, createdAt (epoch millis).
 * Phiên chat AI: xem [AiChat]. Chỉ chủ phiên chat được đọc/ghi.
 */
data class AiMessage(
    val id: String = "",
    val chatId: String = "",
    val role: String = ROLE_USER,
    val content: String = "",
    val createdAt: Long = 0L,
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_MODEL = "model"
    }
}