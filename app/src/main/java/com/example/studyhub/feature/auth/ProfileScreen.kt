package com.example.studyhub.feature.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.ui.theme.ThemeManager
import com.example.studyhub.core.ui.EmptyScreen
import com.example.studyhub.core.ui.studyHubViewModel
import com.example.studyhub.core.util.formatDateTime

/** Khung tab Cá nhân: hồ sơ người dùng hiện tại + đăng xuất (thành viên 1 hoàn thiện). */
@Composable
fun ProfileScreen() {
    val viewModel: AuthViewModel = studyHubViewModel { AuthViewModel(it.authRepository) }
    val user by viewModel.currentUser.collectAsStateWithLifecycle()

    val current = user ?: return EmptyScreen("Chưa đăng nhập")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Cá nhân", style = MaterialTheme.typography.headlineSmall)
        Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(current.displayName, style = MaterialTheme.typography.titleLarge)
                Text(current.email, style = MaterialTheme.typography.bodyMedium)
                Text(current.bio, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Tham gia: ${formatDateTime(current.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        val dark by ThemeManager.isDark.collectAsStateWithLifecycle()
        Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Giao diện tối", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (dark) "Đang dùng nền navy" else "Đang dùng nền xanh nhạt",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = dark, onCheckedChange = ThemeManager::setDark)
            }
        }
        Button(
            onClick = viewModel::logout,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        ) {
            Text("Đăng xuất")
        }
    }
}