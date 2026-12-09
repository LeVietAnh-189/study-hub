package com.example.studyhub.feature.documents

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.ui.LoadingScreen
import com.example.studyhub.core.ui.studyHubViewModel
import com.example.studyhub.core.util.formatDateTime

/**
 * Khung chi tiết tài liệu (thành viên 2).
 * Vùng xem PDF bên dưới là chỗ triển khai PdfRenderer (tải file từ fileUrl về cache rồi render).
 */
@Composable
fun DocumentDetailScreen(documentId: String, onOpenUser: (String) -> Unit) {
    val viewModel: DocumentsViewModel = studyHubViewModel { DocumentsViewModel(it.documentRepository) }
    LaunchedEffect(documentId) { viewModel.loadDocument(documentId) }
    val document by viewModel.selectedDocument.collectAsStateWithLifecycle()

    val doc = document ?: return LoadingScreen()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(doc.title, style = MaterialTheme.typography.headlineSmall)
        Text(doc.subject, style = MaterialTheme.typography.labelLarge)
        TextButton(onClick = { onOpenUser(doc.ownerId) }) {
            Text("Người đăng: ${doc.ownerName}")
        }
        Text(doc.description, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Ngày đăng: ${formatDateTime(doc.createdAt)}",
            style = MaterialTheme.typography.bodySmall,
        )

        Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().height(320.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Khung xem PDF (PdfRenderer)\nThành viên documents triển khai tại đây",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}