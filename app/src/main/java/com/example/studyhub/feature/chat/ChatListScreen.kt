package com.example.studyhub.feature.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.model.Chat
import com.example.studyhub.core.ui.EmptyScreen
import com.example.studyhub.core.ui.LoadingScreen
import com.example.studyhub.core.ui.studyHubViewModel
import com.example.studyhub.core.util.formatDateTime

/**
 * Khung tab Tin nhắn (thành viên 5): danh sách hội thoại 1-1.
 * Mở hội thoại mới từ hồ sơ người đăng bài (UserProfileScreen → openChatWith).
 */
@Composable
fun ChatListScreen(onChatClick: (String) -> Unit) {
    val viewModel: ChatViewModel = studyHubViewModel { ChatViewModel(it.chatRepository, it.authRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    if (uiState.isLoading) return LoadingScreen()
    if (uiState.chats.isEmpty()) return EmptyScreen("Chưa có hội thoại nào")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Tin nhắn", style = MaterialTheme.typography.headlineSmall)
        LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
            items(uiState.chats, key = { it.id }) { chat ->
                val otherId = Chat.otherMember(chat.id, currentUser?.id) ?: chat.id
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        .clickable { onChatClick(chat.id) },
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            uiState.names[otherId] ?: ChatViewModel.FALLBACK_NAME,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(chat.lastMessage, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        Text(
                            formatDateTime(chat.updatedAt),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}