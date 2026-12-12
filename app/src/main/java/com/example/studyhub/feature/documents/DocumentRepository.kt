package com.example.studyhub.feature.documents

import android.net.Uri
import com.example.studyhub.core.model.Document
import kotlinx.coroutines.flow.Flow

/**
 * Hợp đồng feature documents (thành viên 2).
 * Impl thật: Firestore `documents/{docId}` + `users/{uid}/favorites/{documentId}`,
 * file upload qua StorageRepository (Cloudinary), xem PDF bằng PdfRenderer.
 */
interface DocumentRepository {
    /** subject = null → tất cả môn. */
    fun observeDocuments(subject: String?): Flow<List<Document>>
    fun observeFavorites(): Flow<List<Document>>
    suspend fun getDocument(id: String): Document?
    suspend fun search(query: String): List<Document>
    suspend fun upload(
        title: String,
        description: String,
        subject: String,
        fileUri: Uri,
        fileType: String,
    ): Result<Document>
    suspend fun toggleFavorite(documentId: String): Result<Unit>
}