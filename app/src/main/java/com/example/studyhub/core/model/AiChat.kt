package com.example.studyhub.core.model

/**
 * Firestore: `aiChats/{chatId}`
 * Trường: ownerId, documentId (tài liệu đang hỏi), title, createdAt (epoch millis).
 * Tin nhắn: `aiChats/{chatId}/messages/{msgId}` — xem [AiMessage].
 */
data class AiChat(
    val id: String = "",
    val ownerId: String = "",
    val documentId: String = "",
    val title: String = "",
    val createdAt: Long = 0L,
)