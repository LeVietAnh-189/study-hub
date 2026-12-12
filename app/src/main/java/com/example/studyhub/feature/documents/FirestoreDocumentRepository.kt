package com.example.studyhub.feature.documents

import android.net.Uri
import com.example.studyhub.core.data.StorageRepository
import com.example.studyhub.core.data.attempt
import com.example.studyhub.core.data.snapshotFlow
import com.example.studyhub.core.model.Document
import com.example.studyhub.feature.auth.AuthRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Documents thật: Firestore `documents/{docId}` + `users/{uid}/favorites/{documentId}`.
 * File PDF/ảnh upload qua [StorageRepository] (Cloudinary), Firestore chỉ lưu `fileUrl` + `publicId`.
 * Quyền ghi xem firestore.rules (chỉ chủ tài liệu sửa/xoá, yêu thích chỉ chủ tài khoản).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreDocumentRepository(
    private val authRepository: AuthRepository,
    private val storageRepository: StorageRepository,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : DocumentRepository {

    private val documentsCollection get() = firestore.collection(COL_DOCUMENTS)

    private fun currentUid(): Flow<String?> = authRepository.currentUser.map { it?.id }

    override fun observeDocuments(subject: String?): Flow<List<Document>> =
        currentUid().flatMapLatest { uid ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                val query: Query =
                    if (subject == null) documentsCollection else documentsCollection.whereEqualTo("subject", subject)
                query.snapshotFlow(emptyList()) { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> doc.toObject(Document::class.java)?.copy(id = doc.id) }
                        .sortedByDescending { it.createdAt }
                }
            }
        }

    override fun observeFavorites(): Flow<List<Document>> =
        currentUid().flatMapLatest { uid ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                val favoriteIds = firestore.collection(COL_USERS).document(uid).collection(COL_FAVORITES)
                    .snapshotFlow(emptySet()) { snapshot -> snapshot.documents.map { it.id }.toSet() }
                combine(favoriteIds, observeDocuments(null)) { ids, documents ->
                    documents.filter { it.id in ids }
                }
            }
        }

    override fun observeDocument(id: String): Flow<Document?> =
        currentUid().flatMapLatest { uid ->
            if (uid == null) {
                flowOf(null)
            } else {
                documentsCollection.document(id).snapshotFlow<Document?>(null) { snapshot ->
                    snapshot.toObject(Document::class.java)?.copy(id = id)
                }
            }
        }

    override suspend fun getDocument(id: String): Document? =
        documentsCollection.document(id).get().await()
            .toObject(Document::class.java)?.copy(id = id)

    /** Firestore không có tìm kiếm chuỗi con: tải danh sách rồi lọc theo tiêu đề ở máy. */
    override suspend fun search(query: String): List<Document> =
        documentsCollection.get().await().documents
            .mapNotNull { doc -> doc.toObject(Document::class.java)?.copy(id = doc.id) }
            .filter { it.title.contains(query, ignoreCase = true) }
            .sortedByDescending { it.createdAt }

    override suspend fun upload(
        title: String,
        description: String,
        subject: String,
        fileUri: Uri,
        fileType: String,
    ): Result<Document> = attempt {
        val user = authRepository.currentUser.value
            ?: throw IllegalStateException("Bạn cần đăng nhập để đăng tài liệu")
        val resourceType = if (fileType == Document.FILE_TYPE_PDF) "raw" else "image"
        val file = storageRepository.uploadFile(fileUri, "studyhub/documents", resourceType).getOrThrow()

        val ref = documentsCollection.document()
        val document = Document(
            id = ref.id,
            title = title.trim(),
            description = description.trim(),
            subject = subject,
            ownerId = user.id,
            ownerName = user.displayName,
            fileUrl = file.url,
            publicId = file.publicId,
            fileType = fileType,
            createdAt = System.currentTimeMillis(),
        )
        ref.set(document).await()
        document
    }

    override suspend fun toggleFavorite(documentId: String): Result<Unit> = attempt {
        val uid = authRepository.currentUser.value?.id
            ?: throw IllegalStateException("Bạn cần đăng nhập để lưu yêu thích")
        val ref = firestore.collection(COL_USERS).document(uid).collection(COL_FAVORITES).document(documentId)
        if (ref.get().await().exists()) {
            ref.delete().await()
        } else {
            ref.set(mapOf("createdAt" to System.currentTimeMillis())).await()
        }
    }

    override suspend fun updateDocument(
        id: String,
        title: String,
        description: String,
        subject: String,
    ): Result<Document> = attempt {
        val ref = documentsCollection.document(id)
        ref.update(
            mapOf(
                "title" to title.trim(),
                "description" to description.trim(),
                "subject" to subject,
            ),
        ).await()
        ref.get().await().toObject(Document::class.java)?.copy(id = id)
            ?: throw IllegalStateException("Không tìm thấy tài liệu")
    }

    /** Chạy trong [NonCancellable]: listener báo tài liệu mất có thể đưa người dùng rời màn hình (huỷ ViewModel) trước khi dọn yêu thích. */
    override suspend fun deleteDocument(id: String): Result<Unit> = attempt {
        withContext(NonCancellable) {
            documentsCollection.document(id).delete().await()
            // Dọn yêu thích của chính mình; yêu thích của người khác tự biến mất vì danh sách ghép với documents.
            authRepository.currentUser.value?.id?.let { uid ->
                firestore.collection(COL_USERS).document(uid).collection(COL_FAVORITES).document(id).delete().await()
            }
        }
    }

    private companion object {
        const val COL_DOCUMENTS = "documents"
        const val COL_USERS = "users"
        const val COL_FAVORITES = "favorites"
    }
}
