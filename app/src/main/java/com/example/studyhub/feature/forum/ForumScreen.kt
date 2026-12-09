package com.example.studyhub.feature.forum

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyhub.core.model.Question
import com.example.studyhub.core.model.Subjects
import com.example.studyhub.core.ui.EmptyScreen
import com.example.studyhub.core.ui.LoadingScreen
import com.example.studyhub.core.ui.studyHubViewModel

/**
 * Khung tab Diễn đàn (thành viên 3): danh sách câu hỏi + lọc theo môn.
 * Đăng câu hỏi / vote / chọn đáp án đúng triển khai trong QuestionDetailScreen và repo thật.
 */
@Composable
fun ForumScreen(onQuestionClick: (String) -> Unit) {
    val viewModel: ForumViewModel = studyHubViewModel { ForumViewModel(it.forumRepository, it.authRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isLoading) return LoadingScreen()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Diễn đàn", style = MaterialTheme.typography.headlineSmall)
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

        if (uiState.questions.isEmpty()) {
            EmptyScreen("Chưa có câu hỏi nào")
        } else {
            LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
                items(uiState.questions, key = { it.id }) { question ->
                    QuestionCard(question = question, onClick = { onQuestionClick(question.id) })
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(question: Question, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(question.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "${question.subject} • ${question.authorName}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "▲ ${question.voteCount} • ${question.answerCount} trả lời" +
                    if (question.acceptedAnswerId != null) " • đã có đáp án đúng" else "",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}