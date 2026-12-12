package com.example.studyhub.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.model.AiMessage
import com.example.studyhub.core.ui.EmptyScreen
import com.example.studyhub.core.ui.studyHubViewModel

/**
 * Khung tab Hỏi AI (thành viên 4): chọn tài liệu → hỏi đáp trên tài liệu,
 * lịch sử chat, đăng câu hỏi sang forum. Impl thật dùng Firebase AI Logic (Gemini).
 */
@Composable
fun AiChatScreen(initialDocumentId: String? = null) {
    val viewModel: AiViewModel = studyHubViewModel {
        AiViewModel(it.aiRepository, it.documentRepository, it.forumRepository)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Mở từ màn chi tiết tài liệu: tự chọn tài liệu đó (một lần, khi danh sách đã nạp).
    val documentsLoaded = uiState.documents.isNotEmpty()
    LaunchedEffect(initialDocumentId, documentsLoaded) {
        if (initialDocumentId != null && documentsLoaded && uiState.selectedDocumentId == null) {
            viewModel.selectDocument(initialDocumentId)
        }
    }

    LaunchedEffect(uiState.forumPostMessage) {
        uiState.forumPostMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearForumPostMessage()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Hỏi AI", style = MaterialTheme.typography.headlineSmall)
        Text("Chọn tài liệu để hỏi:", style = MaterialTheme.typography.bodyMedium)
        LazyRow(modifier = Modifier.padding(top = 4.dp)) {
            items(uiState.documents, key = { it.id }) { document ->
                FilterChip(
                    selected = uiState.selectedDocumentId == document.id,
                    onClick = { viewModel.selectDocument(document.id) },
                    label = { Text(document.title) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }

        SnackbarHost(hostState = snackbarHostState)

        if (uiState.activeChatId == null) {
            EmptyScreen("Chọn một tài liệu để bắt đầu hỏi AI")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    MessageBubble(message)
                }
            }
            TextButton(
                onClick = viewModel::postLastQuestionToForum,
                enabled = uiState.messages.any { it.role == AiMessage.ROLE_USER },
            ) {
                Text("Đăng câu hỏi sang diễn đàn")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = uiState.input,
                    onValueChange = viewModel::onInputChange,
                    label = { Text("Nhập câu hỏi...") },
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = viewModel::send,
                    enabled = !uiState.isSending && uiState.input.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gửi")
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: AiMessage) {
    val isUser = message.role == AiMessage.ROLE_USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
            ),
        ) {
            Text(message.content, modifier = Modifier.padding(12.dp))
        }
    }
}