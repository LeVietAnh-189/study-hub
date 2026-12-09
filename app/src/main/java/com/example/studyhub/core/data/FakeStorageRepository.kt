package com.example.studyhub.core.data

import android.net.Uri
import kotlinx.coroutines.delay

/** Fake storage: trả kết quả mẫu, không cần mạng / cấu hình Cloudinary. */
class FakeStorageRepository : StorageRepository {
    override suspend fun uploadFile(
        uri: Uri,
        folder: String,
        resourceType: String,
    ): Result<UploadedFile> {
        delay(500)
        return Result.success(
            UploadedFile(
                url = "https://res.cloudinary.com/demo/$resourceType/upload/sample",
                publicId = "$folder/sample",
                resourceType = resourceType,
            )
        )
    }
}