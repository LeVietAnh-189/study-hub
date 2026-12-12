package com.example.studyhub.feature.ai

import com.example.studyhub.core.model.AiChat
import com.example.studyhub.core.model.AiMessage
import com.example.studyhub.core.model.Document
import com.example.studyhub.feature.auth.AuthRepository
import com.example.studyhub.feature.documents.DocumentRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Hỏi đáp trên tài liệu bằng Gemini (Firebase AI Logic, backend Gemini Developer API).
 * Phiên chat và tin nhắn lưu Firestore `aiChats/{chatId}` + `aiChats/{chatId}/messages/{msgId}`.
 *
 * Mỗi lượt hỏi gửi kèm file tài liệu (PDF/ảnh tải từ Cloudinary) và toàn bộ lịch sử phiên làm ngữ cảnh.
 * File chỉ giữ lại bản của tài liệu vừa dùng gần nhất trong RAM.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirebaseAiRepository(
    private val authRepository: AuthRepository,
    private val documentRepository: DocumentRepository,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : AiRepository {

    private val model: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content { text(SYSTEM_INSTRUCTION) },
        )
    }

    private class CachedFile(val documentId: String, val fileUrl: String, val mimeType: String, val bytes: ByteArray)

    @Volatile
    private var cachedFile: CachedFile? = null

    override fun observeSessions(): Flow<List<AiChat>> =
        authRepository.currentUser
            .map { it?.id }
            .flatMapLatest { uid ->
                if (uid == null) flowOf(emptyList()) else sessionsOf(uid)
            }

    private fun sessionsOf(uid: String): Flow<List<AiChat>> = callbackFlow {
        val registration = firestore.collection(COL_AI_CHATS)
            .whereEqualTo("ownerId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val sessions = snapshot?.documents.orEmpty()
                    .mapNotNull { doc -> doc.toObject(AiChat::class.java)?.copy(id = doc.id) }
                    .sortedByDescending { it.createdAt }
                trySend(sessions)
            }
        awaitClose { registration.remove() }
    }.catch { e ->
        Log.w(TAG, "Lỗi đọc phiên chat AI", e)
        emit(emptyList())
    }

    override fun observeMessages(chatId: String): Flow<List<AiMessage>> = callbackFlow {
        val registration = messagesOf(chatId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents.orEmpty()
                    .mapNotNull { doc -> doc.toObject(AiMessage::class.java)?.copy(id = doc.id, chatId = chatId) }
                trySend(messages)
            }
        awaitClose { registration.remove() }
    }.catch { e ->
        Log.w(TAG, "Lỗi đọc tin nhắn AI", e)
        emit(emptyList())
    }

    override suspend fun createSession(documentId: String, title: String): Result<AiChat> = attempt {
        val uid = requireUid()
        val ref = firestore.collection(COL_AI_CHATS).document()
        val session = AiChat(
            id = ref.id,
            ownerId = uid,
            documentId = documentId,
            title = title,
            createdAt = System.currentTimeMillis(),
        )
        ref.set(session).await()
        session
    }

    override suspend fun ask(chatId: String, prompt: String): Result<AiMessage> = attempt {
        require(prompt.isNotBlank()) { "Câu hỏi trống" }
        val uid = requireUid()

        val sessionSnapshot = firestore.collection(COL_AI_CHATS).document(chatId).get().await()
        val session = sessionSnapshot.toObject(AiChat::class.java)
            ?.takeIf { it.ownerId == uid }
            ?: throw IllegalStateException("Không tìm thấy phiên chat")
        val document = documentRepository.getDocument(session.documentId)
            ?: throw IllegalStateException("Tài liệu của phiên chat không còn tồn tại")

        val history = messagesOf(chatId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .get().await()
            .documents.mapNotNull { it.toObject(AiMessage::class.java) }

        saveMessage(chatId, AiMessage.ROLE_USER, prompt.trim())

        val file = loadFile(document)
        val contents = buildContents(file, history, prompt.trim())
        val answer = model.generateContent(contents).text?.trim()
        if (answer.isNullOrEmpty()) throw IllegalStateException("AI không trả lời (có thể bị bộ lọc an toàn chặn)")

        saveMessage(chatId, AiMessage.ROLE_MODEL, answer)
    }

    private fun messagesOf(chatId: String) =
        firestore.collection(COL_AI_CHATS).document(chatId).collection(COL_MESSAGES)

    private suspend fun saveMessage(chatId: String, role: String, content: String): AiMessage {
        val ref = messagesOf(chatId).document()
        val message = AiMessage(
            id = ref.id,
            chatId = chatId,
            role = role,
            content = content,
            createdAt = System.currentTimeMillis(),
        )
        ref.set(message).await()
        return message
    }

    /** Lượt đầu mang file tài liệu, kế đó là lịch sử phiên, cuối cùng là câu hỏi mới. */
    private fun buildContents(file: CachedFile, history: List<AiMessage>, prompt: String): List<Content> {
        val contents = ArrayList<Content>(history.size + 3)
        contents += content("user") {
            inlineData(file.bytes, file.mimeType)
            text("Đây là tài liệu học tập. Hãy trả lời các câu hỏi sau dựa trên tài liệu này.")
        }
        contents += content("model") { text("Tôi đã đọc tài liệu. Bạn cứ đặt câu hỏi.") }
        history.forEach { message ->
            val role = if (message.role == AiMessage.ROLE_MODEL) "model" else "user"
            contents += content(role) { text(message.content) }
        }
        contents += content("user") { text(prompt) }
        return contents
    }

    private suspend fun loadFile(document: Document): CachedFile {
        cachedFile?.takeIf { it.documentId == document.id && it.fileUrl == document.fileUrl }?.let { return it }
        val mimeType = mimeTypeOf(document)
        val bytes = withContext(Dispatchers.IO) { download(document.fileUrl) }
        return CachedFile(document.id, document.fileUrl, mimeType, bytes).also { cachedFile = it }
    }

    private fun mimeTypeOf(document: Document): String {
        if (document.fileType == Document.FILE_TYPE_PDF) return "application/pdf"
        return when (document.fileUrl.substringBefore('?').substringAfterLast('.', "").lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
    }

    private fun download(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Không tải được tài liệu (HTTP ${connection.responseCode})")
            }
            if (connection.contentLengthLong > MAX_FILE_BYTES) throw fileTooLarge()
            return connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(BUFFER_BYTES)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (out.size() + read > MAX_FILE_BYTES) throw fileTooLarge()
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun fileTooLarge() =
        IllegalStateException("Tài liệu quá lớn để gửi cho AI (tối đa ${MAX_FILE_BYTES / 1024 / 1024} MB)")

    private fun requireUid(): String =
        authRepository.currentUser.value?.id ?: throw IllegalStateException("Bạn cần đăng nhập để dùng Hỏi AI")

    /** runCatching nhưng không nuốt CancellationException. */
    private inline fun <T> attempt(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private companion object {
        const val TAG = "FirebaseAiRepository"
        const val COL_AI_CHATS = "aiChats"
        const val COL_MESSAGES = "messages"
        const val MODEL_NAME = "gemini-2.5-flash"
        const val SYSTEM_INSTRUCTION =
            "Bạn là trợ lý học tập của StudyHub. Trả lời bằng tiếng Việt, ngắn gọn, dễ hiểu, " +
                "dựa trên tài liệu người dùng cung cấp. Nếu tài liệu không có thông tin để trả lời, " +
                "hãy nói rõ điều đó thay vì đoán."
        const val TIMEOUT_MS = 30_000

        // Gemini inline data giới hạn ~20 MB cho cả request; chừa chỗ cho lịch sử chat.
        const val MAX_FILE_BYTES = 15 * 1024 * 1024
        const val BUFFER_BYTES = 16 * 1024
    }
}
