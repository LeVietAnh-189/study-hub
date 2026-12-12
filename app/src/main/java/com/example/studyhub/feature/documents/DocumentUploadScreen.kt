package com.example.studyhub.feature.documents

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.model.Document
import com.example.studyhub.core.model.Subjects
import com.example.studyhub.core.ui.studyHubViewModel

/** Dung lượng tối đa mỗi file: giới hạn upload của gói Cloudinary miễn phí và của Gemini khi hỏi AI. */
private const val MAX_FILE_BYTES = 10L * 1024 * 1024

/**
 * Màn đăng tài liệu: nhập tiêu đề/mô tả, chọn môn, chọn file PDF hoặc ảnh rồi upload
 * (Cloudinary qua [DocumentRepository.upload]). Upload xong gọi [onUploaded].
 */
@Composable
fun DocumentUploadScreen(onUploaded: () -> Unit, onCancel: () -> Unit) {
    val viewModel: DocumentUploadViewModel = studyHubViewModel { DocumentUploadViewModel(it.documentRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val contentResolver = LocalContext.current.contentResolver

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        when (val result = describeFile(contentResolver, uri)) {
            is FileCheck.Ok -> viewModel.onFilePicked(result.file)
            is FileCheck.Rejected -> viewModel.showError(result.reason)
        }
    }

    LaunchedEffect(uiState.uploadedDocumentId) {
        if (uiState.uploadedDocumentId != null) onUploaded()
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Đăng tài liệu", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = uiState.title,
            onValueChange = viewModel::onTitleChange,
            label = { Text("Tiêu đề") },
            singleLine = true,
            enabled = !uiState.isUploading,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = uiState.description,
            onValueChange = viewModel::onDescriptionChange,
            label = { Text("Mô tả") },
            minLines = 3,
            enabled = !uiState.isUploading,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Môn học", style = MaterialTheme.typography.labelLarge)
        LazyRow {
            items(Subjects.ALL) { subject ->
                FilterChip(
                    selected = uiState.subject == subject,
                    onClick = { viewModel.onSubjectChange(subject) },
                    enabled = !uiState.isUploading,
                    label = { Text(subject) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }

        Text("File (PDF hoặc ảnh, tối đa 10 MB)", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(
            onClick = { pickFile.launch(arrayOf("application/pdf", "image/*")) },
            enabled = !uiState.isUploading,
        ) {
            Text(uiState.file?.name ?: "Chọn file")
        }

        SnackbarHost(hostState = snackbarHostState)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = viewModel::submit, enabled = uiState.canSubmit) {
                Text("Đăng")
            }
            OutlinedButton(onClick = onCancel, enabled = !uiState.isUploading) {
                Text("Huỷ")
            }
            if (uiState.isUploading) CircularProgressIndicator(modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private sealed interface FileCheck {
    data class Ok(val file: PickedFile) : FileCheck
    data class Rejected(val reason: String) : FileCheck
}

/** Đọc loại, tên, dung lượng của file đã chọn và loại bỏ file không hợp lệ. */
private fun describeFile(contentResolver: ContentResolver, uri: Uri): FileCheck {
    val mimeType = contentResolver.getType(uri).orEmpty()
    val fileType = when {
        mimeType == "application/pdf" -> Document.FILE_TYPE_PDF
        mimeType.startsWith("image/") -> Document.FILE_TYPE_IMAGE
        else -> return FileCheck.Rejected("Chỉ hỗ trợ file PDF hoặc ảnh")
    }
    var name = uri.lastPathSegment.orEmpty()
    var size = -1L
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)?.let { name = it }
                if (!cursor.isNull(1)) size = cursor.getLong(1)
            }
        }
    if (size > MAX_FILE_BYTES) return FileCheck.Rejected("File quá lớn (tối đa 10 MB)")
    return FileCheck.Ok(PickedFile(uri, name, fileType))
}
