package com.example.studyhub.feature.chat

import com.example.studyhub.core.data.attempt
import com.example.studyhub.core.data.snapshotFlow
import com.example.studyhub.core.model.Chat
import com.example.studyhub.core.model.Message
import com.example.studyhub.feature.auth.AuthRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Chat 1-1 thật: Firestore `chats/{chatId}` + `chats/{chatId}/messages/{msgId}`, realtime bằng snapshot listener.
 * chatId = [Chat.idFor] nên mở lại cùng một cặp người dùng luôn ra cùng một hội thoại.
 * Chỉ thành viên đọc/ghi được (firestore.rules).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreChatRepository(
    private val authRepository: AuthRepository,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ChatRepository {

    private val chats get() = firestore.collection(COL_CHATS)

    /** Hội thoại chưa có tin nhắn nào (mới mở từ hồ sơ) không hiện trong danh sách. */
    override fun observeChats(): Flow<List<Chat>> =
        authRepository.currentUser.map { it?.id }.flatMapLatest { uid ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                chats.whereArrayContains("members", uid).snapshotFlow(emptyList()) { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> doc.toObject(Chat::class.java)?.copy(id = doc.id) }
                        .filter { it.lastMessage.isNotBlank() }
                        .sortedByDescending { it.updatedAt }
                }
            }
        }

    override fun observeMessages(chatId: String): Flow<List<Message>> =
        authRepository.currentUser.map { it?.id }.flatMapLatest { uid ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                chats.document(chatId).collection(COL_MESSAGES)
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .snapshotFlow(emptyList()) { snapshot ->
                        snapshot.documents.mapNotNull { doc ->
                            doc.toObject(Message::class.java)?.copy(id = doc.id, chatId = chatId)
                        }
                    }
            }
        }

    override suspend fun openChatWith(otherUserId: String): Result<Chat> = attempt {
        val uid = requireUid()
        require(otherUserId != uid) { "Không thể nhắn tin cho chính mình" }
        val id = Chat.idFor(uid, otherUserId)
        val members = listOf(uid, otherUserId).sorted()
        // Chưa có hội thoại thì rules không cho get() (resource null), nên dùng set merge:
        // tạo mới nếu chưa có, còn nếu đã có thì chỉ ghi lại members y nguyên (rules cho phép update).
        chats.document(id).set(mapOf("members" to members), SetOptions.merge()).await()
        Chat(id = id, members = members)
    }

    override suspend fun sendMessage(chatId: String, text: String): Result<Message> = attempt {
        val content = text.trim()
        require(content.isNotEmpty()) { "Tin nhắn trống" }
        require(content.length <= MAX_MESSAGE_LENGTH) { "Tin nhắn quá dài (tối đa $MAX_MESSAGE_LENGTH ký tự)" }
        val uid = requireUid()
        val chatRef = chats.document(chatId)
        val messageRef = chatRef.collection(COL_MESSAGES).document()
        val message = Message(
            id = messageRef.id,
            chatId = chatId,
            senderId = uid,
            text = content,
            createdAt = System.currentTimeMillis(),
        )
        firestore.runBatch { batch ->
            batch.set(messageRef, message)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to content,
                    "lastSenderId" to uid,
                    "updatedAt" to message.createdAt,
                ),
            )
        }.await()
        message
    }

    private fun requireUid(): String =
        authRepository.currentUser.value?.id ?: throw IllegalStateException("Bạn cần đăng nhập để nhắn tin")

    private companion object {
        const val COL_CHATS = "chats"
        const val COL_MESSAGES = "messages"
        const val MAX_MESSAGE_LENGTH = 2000
    }
}
