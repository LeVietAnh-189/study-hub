package com.example.studyhub.feature.chat

import com.example.studyhub.core.model.Chat
import com.example.studyhub.core.model.Message
import kotlinx.coroutines.flow.Flow

/**
 * Hợp đồng feature chat (thành viên 5).
 * Impl thật: Firestore `chats/{chatId}` + `chats/{chatId}/messages/{msgId}`,
 * realtime bằng snapshot listener; chỉ thành viên được đọc/ghi (firestore.rules).
 * chatId = Chat.idFor(uid1, uid2) — mở chat từ hồ sơ người đăng bài.
 */
interface ChatRepository {
    /** Các hội thoại của người dùng hiện tại. */
    fun observeChats(): Flow<List<Chat>>
    fun observeMessages(chatId: String): Flow<List<Message>>

    /** Mở (hoặc tạo) hội thoại 1-1 với người dùng khác. */
    suspend fun openChatWith(otherUserId: String): Result<Chat>
    suspend fun sendMessage(chatId: String, text: String): Result<Message>
}