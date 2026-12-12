package com.example.studyhub.feature.forum

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.model.Answer
import com.example.studyhub.core.ui.LoadingScreen
import com.example.studyhub.core.ui.studyHubViewModel

/** Chi tiết câu hỏi: trả lời, vote, chọn đáp án đúng (chỉ chủ câu hỏi). */
@Composable
fun QuestionDetailScreen(questionId: String, onOpenUser: (String) -> Unit) {
    val viewModel: ForumViewModel = studyHubViewModel { ForumViewModel(it.forumRepository, it.authRepository) }
    // Giữ nguyên Flow giữa các lần recompose để không đăng ký lại snapshot listener.
    val questionFlow = remember(questionId) { viewModel.observeQuestion(questionId) }
    val answersFlow = remember(questionId) { viewModel.observeAnswers(questionId) }
    val question by questionFlow.collectAsStateWithLifecycle(initialValue = null)
    val answers by answersFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    val q = question ?: return LoadingScreen()
    var answerText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(q.title, style = MaterialTheme.typography.headlineSmall)
        Text(q.subject, style = MaterialTheme.typography.labelLarge)
        TextButton(onClick = { onOpenUser(q.authorId) }) {
            Text("Người hỏi: ${q.authorName}")
        }
        Text(q.body, style = MaterialTheme.typography.bodyMedium)
        SnackbarHost(hostState = snackbarHostState)

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = { viewModel.voteQuestion(q.id, +1) }) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Vote lên")
            }
            Text("${q.voteCount}")
            IconButton(onClick = { viewModel.voteQuestion(q.id, -1) }) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Vote xuống")
            }
        }

        Text("Trả lời (${answers.size})", style = MaterialTheme.typography.titleMedium)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(answers, key = { it.id }) { answer ->
                AnswerCard(
                    answer = answer,
                    isAccepted = q.acceptedAnswerId == answer.id,
                    canAccept = currentUser?.id == q.authorId,
                    onVote = { value -> viewModel.voteAnswer(q.id, answer.id, value) },
                    onAccept = { viewModel.acceptAnswer(q.id, answer.id) },
                    onOpenUser = onOpenUser,
                )
            }
        }

        OutlinedTextField(
            value = answerText,
            onValueChange = { answerText = it },
            label = { Text("Viết trả lời...") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { viewModel.postAnswer(q.id, answerText) { answerText = "" } },
            enabled = answerText.isNotBlank() && !uiState.isPosting,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text("Gửi trả lời")
        }
    }
}

@Composable
private fun AnswerCard(
    answer: Answer,
    isAccepted: Boolean,
    canAccept: Boolean,
    onVote: (Int) -> Unit,
    onAccept: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(answer.body, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { onOpenUser(answer.authorId) }) {
                Text(answer.authorName, style = MaterialTheme.typography.labelMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onVote(+1) }) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Vote lên")
                }
                Text("${answer.voteCount}")
                IconButton(onClick = { onVote(-1) }) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Vote xuống")
                }
                if (isAccepted) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Đáp án đúng",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(" Đáp án đúng", style = MaterialTheme.typography.labelMedium)
                } else if (canAccept) {
                    TextButton(onClick = onAccept) { Text("Chọn đáp án đúng") }
                }
            }
        }
    }
}