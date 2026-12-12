package com.example.studyhub.core.model

/**
 * Firestore: `chats/{chatId}` — chat 1-1 realtime.
 * chatId = hai uid sắp xếp tăng dần nối bằng "_" (vd "u1_u2") để mở chat không trùng.
 * Trường: members (mảng đúng 2 uid), lastMessage, lastSenderId, updatedAt (epoch millis).
 * Tin nhắn: `chats/{chatId}/messages/{msgId}` — xem [Message].
 * Chỉ thành viên trong members được đọc/ghi — xem firestore.rules.
 */
data class Chat(
    val id: String = "",
    val members: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val updatedAt: Long = 0L,
) {
    companion object {
        /** Quy ước tạo id hội thoại 1-1, dùng chung cho client và rules. */
        fun idFor(uid1: String, uid2: String): String =
            listOf(uid1, uid2).sorted().joinToString("_")

        /** Ngược của [idFor]: uid của người còn lại trong [chatId] (uid Firebase không chứa "_"). */
        fun otherMember(chatId: String, myUid: String?): String? =
            chatId.split("_").firstOrNull { it != myUid }
    }
}