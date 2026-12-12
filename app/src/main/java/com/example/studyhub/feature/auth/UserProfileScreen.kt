package com.example.studyhub.feature.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.ui.LoadingScreen
import com.example.studyhub.core.ui.EmptyScreen
import com.example.studyhub.core.ui.studyHubViewModel

/**
 * Hồ sơ người dùng khác — mở từ tên người đăng bài/tài liệu.
 * Nút "Nhắn tin" mở chat 1-1 (feature chat).
 */
@Composable
fun UserProfileScreen(userId: String, onMessageClick: (String) -> Unit) {
    val viewModel: AuthViewModel = studyHubViewModel { AuthViewModel(it.authRepository) }
    LaunchedEffect(userId) { viewModel.loadUser(userId) }
    val user by viewModel.selectedUser.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val lookupDone by viewModel.userLookupDone.collectAsStateWithLifecycle()
    if (!lookupDone) return LoadingScreen()
    val profile = user ?: return EmptyScreen("Không tìm thấy người dùng")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Hồ sơ", style = MaterialTheme.typography.headlineSmall)
        Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                Text(profile.email, style = MaterialTheme.typography.bodyMedium)
                Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
            }
        }
        // Không nhắn tin cho chính mình (openChatWith từ chối).
        if (profile.id != currentUser?.id) {
            Button(
                onClick = { onMessageClick(profile.id) },
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            ) {
                Text("Nhắn tin")
            }
        }
    }
}