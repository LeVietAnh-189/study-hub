package com.example.studyhub.core.model

/**
 * Firestore: `documents/{docId}`
 * Trường: title, description, subject, ownerId, ownerName,
 *         fileUrl (Cloudinary secure_url), publicId (Cloudinary),
 *         fileType ("pdf" | "image"), createdAt (epoch millis).
 * Chỉ chủ tài liệu (ownerId) được sửa/xoá — xem firestore.rules.
 */
data class Document(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val fileUrl: String = "",
    val publicId: String = "",
    val fileType: String = FILE_TYPE_PDF,
    val createdAt: Long = 0L,
) {
    companion object {
        const val FILE_TYPE_PDF = "pdf"
        const val FILE_TYPE_IMAGE = "image"
    }
}