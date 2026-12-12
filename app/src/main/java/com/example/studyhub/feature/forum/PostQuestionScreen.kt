package com.example.studyhub.feature.forum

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.model.Subjects
import com.example.studyhub.core.ui.studyHubViewModel

/** Màn đặt câu hỏi mới: tiêu đề, nội dung, môn. Đăng xong chuyển sang chi tiết câu hỏi. */
@Composable
fun PostQuestionScreen(onPosted: (String) -> Unit, onCancel: () -> Unit) {
    val viewModel: ForumViewModel = studyHubViewModel { ForumViewModel(it.forumRepository, it.authRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf<String?>(null) }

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
        Text("Đặt câu hỏi", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Tiêu đề") },
            singleLine = true,
            enabled = !uiState.isPosting,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Nội dung") },
            minLines = 4,
            enabled = !uiState.isPosting,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Môn học", style = MaterialTheme.typography.labelLarge)
        LazyRow {
            items(Subjects.ALL) { option ->
                FilterChip(
                    selected = subject == option,
                    onClick = { subject = option },
                    enabled = !uiState.isPosting,
                    label = { Text(option) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }

        SnackbarHost(hostState = snackbarHostState)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { subject?.let { viewModel.postQuestion(title, body, it, onPosted) } },
                enabled = !uiState.isPosting && title.isNotBlank() && subject != null,
            ) { Text("Đăng") }
            OutlinedButton(onClick = onCancel, enabled = !uiState.isPosting) { Text("Huỷ") }
            if (uiState.isPosting) CircularProgressIndicator(modifier = Modifier.padding(start = 8.dp))
        }
    }
}
