package com.example.studyhub.core.data

import android.net.Uri

/** Kết quả upload file lên storage (Cloudinary). */
data class UploadedFile(
    val url: String,
    val publicId: String,
    val resourceType: String,
)

/**
 * Interface bọc storage file PDF/ảnh.
 * Impl thật: [CloudinaryStorageRepository] (unsigned upload).
 * Impl fake: [FakeStorageRepository] — dùng khi chưa cấu hình Cloudinary.
 */
interface StorageRepository {
    /**
     * @param resourceType "raw" cho PDF, "image" cho ảnh.
     */
    suspend fun uploadFile(uri: Uri, folder: String, resourceType: String): Result<UploadedFile>
}