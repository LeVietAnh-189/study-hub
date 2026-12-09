package com.example.studyhub.core.model

/**
 * Firestore: `chats/{chatId}/messages/{msgId}`
 * Trường: chatId, senderId, text, createdAt (epoch millis).
 * Realtime: client lắng nghe snapshot listener, sắp xếp theo createdAt.
 */
data class Message(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val text: String = "",
    val createdAt: Long = 0L,
)