package com.example.studyhub.feature.documents

import android.net.Uri
import com.example.studyhub.core.data.SampleData
import com.example.studyhub.core.data.StorageRepository
import com.example.studyhub.core.model.Document
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Fake documents: dữ liệu mẫu trong RAM, upload đi qua StorageRepository (fake). */
class FakeDocumentRepository(
    private val storageRepository: StorageRepository,
) : DocumentRepository {

    private val documents = MutableStateFlow(SampleData.documents)
    private val favorites = MutableStateFlow<List<Document>>(emptyList())

    override fun observeDocuments(subject: String?): Flow<List<Document>> =
        documents.map { list -> if (subject == null) list else list.filter { it.subject == subject } }

    override fun observeFavorites(): Flow<List<Document>> = favorites

    override suspend fun getDocument(id: String): Document? =
        documents.value.find { it.id == id }

    override suspend fun search(query: String): List<Document> =
        documents.value.filter { it.title.contains(query, ignoreCase = true) }

    override suspend fun upload(
        title: String,
        description: String,
        subject: String,
        fileUri: Uri,
        fileType: String,
    ): Result<Document> {
        val resourceType = if (fileType == Document.FILE_TYPE_PDF) "raw" else "image"
        val uploaded = storageRepository.uploadFile(fileUri, "studyhub/documents", resourceType)
        return uploaded.map { file ->
            val document = Document(
                id = "d${System.currentTimeMillis()}",
                title = title,
                description = description,
                subject = subject,
                ownerId = SampleData.CURRENT_USER_ID,
                ownerName = SampleData.currentUser.displayName,
                fileUrl = file.url,
                publicId = file.publicId,
                fileType = fileType,
                createdAt = System.currentTimeMillis(),
            )
            documents.update { it + document }
            document
        }
    }

    override suspend fun toggleFavorite(documentId: String): Result<Unit> {
        delay(100)
        val document = getDocument(documentId) ?: return Result.success(Unit)
        favorites.update { current ->
            if (current.any { it.id == documentId }) current.filterNot { it.id == documentId }
            else current + document
        }
        return Result.success(Unit)
    }

    override suspend fun updateDocument(
        id: String,
        title: String,
        description: String,
        subject: String,
    ): Result<Document> {
        val current = getDocument(id) ?: return Result.failure(IllegalStateException("Không tìm thấy tài liệu"))
        val updated = current.copy(title = title.trim(), description = description.trim(), subject = subject)
        documents.update { list -> list.map { if (it.id == id) updated else it } }
        return Result.success(updated)
    }

    override suspend fun deleteDocument(id: String): Result<Unit> {
        documents.update { list -> list.filterNot { it.id == id } }
        favorites.update { list -> list.filterNot { it.id == id } }
        return Result.success(Unit)
    }
}