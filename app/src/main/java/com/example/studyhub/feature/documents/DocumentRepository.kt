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

    /** Theo dõi realtime một tài liệu; phát null khi tài liệu không tồn tại (kể cả khi bị xoá lúc đang xem). */
    fun observeDocument(id: String): Flow<Document?>
    suspend fun search(query: String): List<Document>
    suspend fun upload(
        title: String,
        description: String,
        subject: String,
        fileUri: Uri,
        fileType: String,
    ): Result<Document>
    suspend fun toggleFavorite(documentId: String): Result<Unit>

    /** Sửa thông tin (không đổi file). Chỉ chủ tài liệu được sửa. Trả về tài liệu sau khi sửa. */
    suspend fun updateDocument(id: String, title: String, description: String, subject: String): Result<Document>

    /** Xoá tài liệu. Chỉ chủ tài liệu được xoá; file trên Cloudinary không bị xoá (unsigned upload không có quyền). */
    suspend fun deleteDocument(id: String): Result<Unit>
}