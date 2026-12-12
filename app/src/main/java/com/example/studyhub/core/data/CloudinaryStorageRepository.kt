package com.example.studyhub.core.data

import android.content.Context
import android.net.Uri
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.example.studyhub.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Upload unsigned lên Cloudinary. Cloud name / upload preset đọc từ `.env` ở gốc repo
 * qua BuildConfig (xem app/build.gradle.kts), KHÔNG hardcode secret.
 *
 * PDF phải upload với resource_type = "raw" và tài khoản Cloudinary phải bật
 * "Allow delivery of PDF and ZIP files" (Settings → Security).
 *
 * MediaManager chỉ khởi tạo ở lần upload đầu tiên: app không crash lúc mở khi `.env` chưa điền,
 * thay vào đó upload trả về [Result.failure] có thông báo rõ.
 */
class CloudinaryStorageRepository(context: Context) : StorageRepository {

    private val appContext = context.applicationContext

    /** Trả thông báo lỗi cấu hình, null nếu đã sẵn sàng. */
    private fun ensureInitialized(): String? {
        if (BuildConfig.CLOUDINARY_CLOUD_NAME.isBlank() || BuildConfig.CLOUDINARY_UPLOAD_PRESET.isBlank()) {
            return "Chưa cấu hình Cloudinary: điền CLOUDINARY_CLOUD_NAME và CLOUDINARY_UPLOAD_PRESET trong .env rồi build lại"
        }
        synchronized(MediaManager::class.java) {
            try {
                MediaManager.get()
            } catch (_: IllegalStateException) {
                MediaManager.init(appContext, mapOf("cloud_name" to BuildConfig.CLOUDINARY_CLOUD_NAME))
            }
        }
        return null
    }

    override suspend fun uploadFile(
        uri: Uri,
        folder: String,
        resourceType: String,
    ): Result<UploadedFile> {
        ensureInitialized()?.let { return Result.failure(IllegalStateException(it)) }
        return upload(uri, folder, resourceType)
    }

    private suspend fun upload(
        uri: Uri,
        folder: String,
        resourceType: String,
    ): Result<UploadedFile> = suspendCancellableCoroutine { continuation ->
        val callback = object : UploadCallback {
            override fun onStart(requestId: String) {}

            override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {}

            override fun onSuccess(requestId: String, resultData: Map<Any?, Any?>) {
                val url = resultData["secure_url"] as? String
                val publicId = resultData["public_id"] as? String
                if (url == null || publicId == null) {
                    continuation.resume(Result.failure(IllegalStateException("Thiếu secure_url/public_id trong phản hồi Cloudinary")))
                } else {
                    continuation.resume(Result.success(UploadedFile(url, publicId, resourceType)))
                }
            }

            override fun onError(requestId: String, error: ErrorInfo) {
                continuation.resume(Result.failure(IllegalStateException(error.description)))
            }

            override fun onReschedule(requestId: String, error: ErrorInfo) {}
        }

        val requestId = MediaManager.get().upload(uri)
            .unsigned(BuildConfig.CLOUDINARY_UPLOAD_PRESET)
            .option("folder", folder)
            .option("resource_type", resourceType)
            .callback(callback)
            .dispatch()

        continuation.invokeOnCancellation { MediaManager.get().cancelRequest(requestId) }
    }
}
