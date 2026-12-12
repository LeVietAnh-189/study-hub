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
import androidx.compose.runtime.saveable.rememberSaveable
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
fun QuestionDetailScreen(questionId: String, onOpenUser: (String) -> Unit, onDeleted: () -> Unit) {
    val viewModel: ForumViewModel = studyHubViewModel { ForumViewModel(it.forumRepository, it.authRepository) }
    // Giữ nguyên Flow giữa các lần recompose để không đăng ký lại snapshot listener.
    val questionFlow = remember(questionId) { viewModel.observeQuestion(questionId) }
    val answersFlow = remember(questionId) { viewModel.observeAnswers(questionId) }
    val question by questionFlow.collectAsStateWithLifecycle(initialValue = null)
    val answers by answersFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editingQuestion by remember { mutableStateOf(false) }
    var deletingQuestion by remember { mutableStateOf(false) }
    var editingAnswer by remember { mutableStateOf<Answer?>(null) }
    var deletingAnswer by remember { mutableStateOf<Answer?>(null) }

    // Khi hộp thoại sửa/xoá đang mở, lỗi hiện ngay trong hộp thoại thay vì snackbar nằm dưới lớp phủ.
    val dialogOpen = editingQuestion || deletingQuestion || editingAnswer != null || deletingAnswer != null
    LaunchedEffect(uiState.errorMessage, dialogOpen) {
        uiState.errorMessage?.takeIf { !dialogOpen }?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }
    // Câu hỏi từng hiển thị rồi biến mất = đã bị xoá (có thể do người khác): thoát về màn trước.
    // Chưa từng hiển thị mà null là đang tải, không thoát.
    var wasLoaded by rememberSaveable(questionId) { mutableStateOf(false) }
    LaunchedEffect(question) {
        if (question != null) wasLoaded = true else if (wasLoaded) onDeleted()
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
        if (currentUser?.id == q.authorId) {
            Row {
                TextButton(onClick = { editingQuestion = true }) { Text("Sửa") }
                TextButton(onClick = { deletingQuestion = true }) { Text("Xoá") }
            }
        }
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
                    isOwn = currentUser?.id == answer.authorId,
                    onEdit = { editingAnswer = answer },
                    onDelete = { deletingAnswer = answer },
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

    if (editingQuestion) {
        EditQuestionDialog(
            question = q,
            isBusy = uiState.isPosting,
            errorMessage = uiState.errorMessage,
            onSave = { title, body, subject ->
                viewModel.updateQuestion(q.id, title, body, subject) { editingQuestion = false }
            },
            onDismiss = {
                viewModel.clearError()
                editingQuestion = false
            },
        )
    }
    if (deletingQuestion) {
        ConfirmDeleteDialog(
            title = "Xoá câu hỏi?",
            message = "\"${q.title}\" sẽ bị xoá khỏi diễn đàn và không khôi phục được.",
            isBusy = uiState.isPosting,
            errorMessage = uiState.errorMessage,
            onConfirm = { viewModel.deleteQuestion(q.id, onDeleted) },
            onDismiss = {
                viewModel.clearError()
                deletingQuestion = false
            },
        )
    }
    editingAnswer?.let { answer ->
        EditAnswerDialog(
            answer = answer,
            isBusy = uiState.isPosting,
            errorMessage = uiState.errorMessage,
            onSave = { body -> viewModel.updateAnswer(q.id, answer.id, body) { editingAnswer = null } },
            onDismiss = {
                viewModel.clearError()
                editingAnswer = null
            },
        )
    }
    deletingAnswer?.let { answer ->
        ConfirmDeleteDialog(
            title = "Xoá trả lời?",
            message = "Trả lời của bạn sẽ bị xoá và không khôi phục được.",
            isBusy = uiState.isPosting,
            errorMessage = uiState.errorMessage,
            onConfirm = { viewModel.deleteAnswer(q.id, answer.id) { deletingAnswer = null } },
            onDismiss = {
                viewModel.clearError()
                deletingAnswer = null
            },
        )
    }
}

@Composable
private fun AnswerCard(
    answer: Answer,
    isAccepted: Boolean,
    canAccept: Boolean,
    onVote: (Int) -> Unit,
    onAccept: () -> Unit,
    isOwn: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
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
            if (isOwn) {
                Row {
                    TextButton(onClick = onEdit) { Text("Sửa") }
                    if (!isAccepted) TextButton(onClick = onDelete) { Text("Xoá") }
                }
            }
        }
    }
}