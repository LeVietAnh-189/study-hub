package com.example.studyhub.feature.chat

import com.example.studyhub.core.data.SampleData
import com.example.studyhub.core.model.Chat
import com.example.studyhub.core.model.Message
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Fake chat: dữ liệu mẫu trong RAM, chưa realtime thật. */
class FakeChatRepository : ChatRepository {

    private val chats = MutableStateFlow(SampleData.chats)
    private val messages = MutableStateFlow(SampleData.messages)

    override fun observeChats(): Flow<List<Chat>> =
        chats.map { list -> list.filter { SampleData.CURRENT_USER_ID in it.members } }

    override fun observeMessages(chatId: String): Flow<List<Message>> =
        messages.map { list -> list.filter { it.chatId == chatId }.sortedBy { it.createdAt } }

    override suspend fun openChatWith(otherUserId: String): Result<Chat> {
        delay(100)
        val id = Chat.idFor(SampleData.CURRENT_USER_ID, otherUserId)
        chats.value.find { it.id == id }?.let { return Result.success(it) }
        val chat = Chat(
            id = id,
            members = listOf(SampleData.CURRENT_USER_ID, otherUserId).sorted(),
            updatedAt = System.currentTimeMillis(),
        )
        chats.update { it + chat }
        return Result.success(chat)
    }

    override suspend fun sendMessage(chatId: String, text: String): Result<Message> {
        if (text.isBlank()) return Result.failure(IllegalArgumentException("Tin nhắn trống"))
        val message = Message(
            id = "m${System.currentTimeMillis()}",
            chatId = chatId,
            senderId = SampleData.CURRENT_USER_ID,
            text = text,
            createdAt = System.currentTimeMillis(),
        )
        messages.update { it + message }
        chats.update { list ->
            list.map {
                if (it.id == chatId) it.copy(
                    lastMessage = text,
                    lastSenderId = message.senderId,
                    updatedAt = message.createdAt,
                ) else it
            }
        }
        return Result.success(message)
    }
}