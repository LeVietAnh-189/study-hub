package com.example.studyhub.feature.documents

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * File PDF đã tải về cache, mở bằng [PdfRenderer]. PdfRenderer chỉ cho mở một trang cùng lúc
 * nên mọi thao tác render/đóng đi qua một khoá chung.
 */
class PdfFile private constructor(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) : AutoCloseable {

    val pageCount: Int = renderer.pageCount

    private val lock = Any()
    private var closed = false

    /** Render trang [index] vừa [widthPx] điểm ảnh, nền trắng. */
    suspend fun renderPage(index: Int, widthPx: Int): Bitmap = withContext(Dispatchers.IO) {
        synchronized(lock) {
            check(!closed) { "Tài liệu PDF đã đóng" }
            renderer.openPage(index).use { page ->
                val height = (widthPx.toLong() * page.height / page.width).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(widthPx, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            renderer.close()
            descriptor.close()
        }
    }

    companion object {
        private const val TIMEOUT_MS = 30_000
        private const val MAX_BYTES = 25L * 1024 * 1024
        private const val BUFFER_BYTES = 16 * 1024

        /** Tải [url] về [cacheDir] (dùng lại nếu đã tải) rồi mở. */
        suspend fun open(cacheDir: File, url: String): PdfFile = withContext(Dispatchers.IO) {
            val file = File(cacheDir, "pdf_${url.hashCode()}.pdf")
            if (!file.exists()) download(url, file)
            try {
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    PdfFile(descriptor, PdfRenderer(descriptor))
                } catch (e: Exception) {
                    descriptor.close()
                    throw e
                }
            } catch (e: Exception) {
                // File hỏng thì xoá để lần sau tải lại.
                file.delete()
                throw IllegalStateException("Không mở được file PDF", e)
            }
        }

        private fun download(url: String, target: File) {
            val partial = File(target.parentFile, target.name + ".part")
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("Không tải được tài liệu (HTTP ${connection.responseCode})")
                }
                if (connection.contentLengthLong > MAX_BYTES) throw tooLarge()
                var total = 0L
                connection.inputStream.use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_BYTES) throw tooLarge()
                            output.write(buffer, 0, read)
                        }
                    }
                }
                if (!partial.renameTo(target)) throw IllegalStateException("Không lưu được file tạm")
            } catch (e: Exception) {
                partial.delete()
                throw e
            } finally {
                connection.disconnect()
            }
        }

        private fun tooLarge() = IllegalStateException("File PDF quá lớn để xem (tối đa ${MAX_BYTES / 1024 / 1024} MB)")
    }
}
