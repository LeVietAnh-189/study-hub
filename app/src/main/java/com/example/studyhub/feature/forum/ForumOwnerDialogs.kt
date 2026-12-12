package com.example.studyhub.feature.forum

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.studyhub.core.model.Answer
import com.example.studyhub.core.model.Question
import com.example.studyhub.core.model.Subjects

/** Hộp thoại sửa tiêu đề, nội dung, môn của câu hỏi. Chỉ hiện cho chủ câu hỏi. */
@Composable
fun EditQuestionDialog(
    question: Question,
    isBusy: Boolean,
    errorMessage: String?,
    onSave: (title: String, body: String, subject: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(question.title) }
    var body by remember { mutableStateOf(question.body) }
    var subject by remember { mutableStateOf(question.subject) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Sửa câu hỏi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tiêu đề") },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Nội dung") },
                    minLines = 3,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow {
                    items(Subjects.ALL) { option ->
                        FilterChip(
                            selected = subject == option,
                            onClick = { subject = option },
                            enabled = !isBusy,
                            label = { Text(option) },
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                }
                if (errorMessage != null) Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, body, subject) },
                enabled = !isBusy && title.isNotBlank(),
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Huỷ") } },
    )
}

/** Hộp thoại sửa nội dung trả lời. Chỉ hiện cho người viết trả lời. */
@Composable
fun EditAnswerDialog(
    answer: Answer,
    isBusy: Boolean,
    errorMessage: String?,
    onSave: (body: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var body by remember { mutableStateOf(answer.body) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Sửa trả lời") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Nội dung") },
                    minLines = 3,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage != null) Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(body) }, enabled = !isBusy && body.isNotBlank()) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Huỷ") } },
    )
}

/** Hộp thoại xác nhận xoá, dùng cho cả câu hỏi và trả lời. */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    isBusy: Boolean,
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message)
                if (errorMessage != null) Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBusy) {
                Text("Xoá", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Huỷ") } },
    )
}
