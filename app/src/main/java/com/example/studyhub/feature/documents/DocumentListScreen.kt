package com.example.studyhub.feature.documents

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.model.Document
import com.example.studyhub.core.model.Subjects
import com.example.studyhub.core.ui.EmptyScreen
import com.example.studyhub.core.ui.LoadingScreen
import com.example.studyhub.core.ui.studyHubViewModel

/**
 * Tab Tài liệu: danh sách + lọc môn + tìm kiếm + yêu thích + nút mở màn đăng tài liệu.
 */
@Composable
fun DocumentListScreen(onDocumentClick: (String) -> Unit, onUploadClick: () -> Unit) {
    val viewModel: DocumentsViewModel = studyHubViewModel { DocumentsViewModel(it.documentRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    if (uiState.isLoading) return LoadingScreen()

    val visible = uiState.documents.filter {
        uiState.query.isBlank() || it.title.contains(uiState.query, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Tài liệu",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onUploadClick) { Text("Đăng tài liệu") }
        }
        SnackbarHost(hostState = snackbarHostState)
        OutlinedTextField(
            value = uiState.query,
            onValueChange = viewModel::onQueryChange,
            label = { Text("Tìm kiếm tài liệu") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        LazyRow(modifier = Modifier.padding(top = 8.dp)) {
            item {
                FilterChip(
                    selected = uiState.subject == null,
                    onClick = { viewModel.onSubjectChange(null) },
                    label = { Text("Tất cả") },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
            items(Subjects.ALL) { subject ->
                FilterChip(
                    selected = uiState.subject == subject,
                    onClick = { viewModel.onSubjectChange(subject) },
                    label = { Text(subject) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }

        if (visible.isEmpty()) {
            EmptyScreen("Chưa có tài liệu nào")
        } else {
            LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
                items(visible, key = { it.id }) { document ->
                    DocumentCard(
                        document = document,
                        isFavorite = document.id in uiState.favoriteIds,
                        onClick = { onDocumentClick(document.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(document.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentCard(
    document: Document,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(document.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${document.subject} • ${document.ownerName}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Yêu thích",
                )
            }
        }
    }
}