package com.example.studyhub.feature.documents

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.studyhub.StudyHubApp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.studyhub.core.model.Document
import com.example.studyhub.core.ui.LoadingScreen
import com.example.studyhub.core.ui.studyHubViewModel
import com.example.studyhub.core.util.formatDateTime
import kotlinx.coroutines.CancellationException

/** Chiều rộng tối đa khi render trang PDF, để mỗi bitmap không quá lớn. */
private const val MAX_PAGE_WIDTH_PX = 1440

private sealed interface PdfState {
    data object Loading : PdfState
    data class Ready(val file: PdfFile) : PdfState
    data class Failed(val message: String) : PdfState
}

/**
 * Chi tiết tài liệu: thông tin + vùng xem file. PDF tải về cache rồi render từng trang bằng
 * PdfRenderer; ảnh hiển thị bằng Coil.
 */
@Composable
fun DocumentDetailScreen(
    documentId: String,
    onOpenUser: (String) -> Unit,
    onAskAi: (String) -> Unit,
    onDeleted: () -> Unit,
) {
    val viewModel: DocumentsViewModel = studyHubViewModel { DocumentsViewModel(it.documentRepository) }
    LaunchedEffect(documentId) { viewModel.loadDocument(documentId) }
    val document by viewModel.selectedDocument.collectAsStateWithLifecycle()

    // Tài liệu từng hiển thị rồi biến mất = đã bị xoá (có thể do chủ tài liệu): thoát về màn trước.
    // Chưa từng hiển thị mà null là đang tải, không thoát.
    var wasLoaded by rememberSaveable(documentId) { mutableStateOf(false) }
    LaunchedEffect(document) {
        if (document != null) wasLoaded = true else if (wasLoaded) onDeleted()
    }
    val doc = document ?: return LoadingScreen()
    val app = LocalContext.current.applicationContext as StudyHubApp
    val currentUser by app.container.authRepository.currentUser.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOwner = currentUser?.id == doc.ownerId
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val isPdf = doc.fileType == Document.FILE_TYPE_PDF
    val pdfState = rememberPdfState(doc.fileUrl, enabled = isPdf)

    val pageWidthPx = with(LocalDensity.current) {
        (LocalConfiguration.current.screenWidthDp.dp - 32.dp).roundToPx().coerceIn(1, MAX_PAGE_WIDTH_PX)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column {
                Text(doc.title, style = MaterialTheme.typography.headlineSmall)
                Text(doc.subject, style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { onOpenUser(doc.ownerId) }) {
                    Text("Người đăng: ${doc.ownerName}")
                }
                Text(doc.description, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { onAskAi(doc.id) }, modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("Hỏi AI về tài liệu này")
                }
                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showEdit = true }) { Text("Sửa") }
                        OutlinedButton(onClick = { showDelete = true }) { Text("Xoá") }
                    }
                }
                Text(
                    "Ngày đăng: ${formatDateTime(doc.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (!isPdf) {
            item {
                AsyncImage(
                    model = doc.fileUrl,
                    contentDescription = doc.title,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            when (val state = pdfState.value) {
                PdfState.Loading -> item { Centered { CircularProgressIndicator() } }
                is PdfState.Failed -> item { Centered { Text(state.message) } }
                is PdfState.Ready -> items(count = state.file.pageCount, key = { it }) { index ->
                    PdfPage(state.file, index, pageWidthPx)
                }
            }
        }
    }

    if (showEdit) {
        EditDocumentDialog(
            document = doc,
            isBusy = uiState.isBusy,
            errorMessage = uiState.errorMessage,
            onSave = { title, description, subject ->
                viewModel.updateDocument(title, description, subject) { showEdit = false }
            },
            onDismiss = {
                viewModel.clearError()
                showEdit = false
            },
        )
    }
    if (showDelete) {
        DeleteDocumentDialog(
            title = doc.title,
            isBusy = uiState.isBusy,
            errorMessage = uiState.errorMessage,
            onConfirm = { viewModel.deleteDocument(onDeleted) },
            onDismiss = {
                viewModel.clearError()
                showDelete = false
            },
        )
    }
}

@Composable
private fun rememberPdfState(url: String, enabled: Boolean): State<PdfState> {
    val cacheDir = LocalContext.current.cacheDir
    val state = produceState<PdfState>(PdfState.Loading, url, enabled) {
        if (!enabled) return@produceState
        value = PdfState.Loading
        value = try {
            PdfState.Ready(PdfFile.open(cacheDir, url))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PdfState.Failed(e.message ?: "Không mở được tài liệu")
        }
    }
    // Đóng file khi đổi tài liệu hoặc rời màn hình.
    DisposableEffect(state.value) {
        val current = state.value
        onDispose { (current as? PdfState.Ready)?.file?.close() }
    }
    return state
}

@Composable
private fun PdfPage(file: PdfFile, index: Int, widthPx: Int) {
    val page by produceState<Result<Bitmap>?>(null, file, index, widthPx) {
        value = try {
            Result.success(file.renderPage(index, widthPx))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    when (val result = page) {
        null -> Centered(height = 400) { CircularProgressIndicator() }
        else -> result.fold(
            onSuccess = { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Trang ${index + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            onFailure = { Centered(height = 120) { Text("Không hiển thị được trang ${index + 1}") } },
        )
    }
}

@Composable
private fun Centered(height: Int = 200, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(height.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}
