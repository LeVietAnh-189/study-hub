package com.example.studyhub.feature.documents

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
import com.example.studyhub.core.model.Document
import com.example.studyhub.core.model.Subjects

/** Hộp thoại sửa tiêu đề, mô tả, môn của tài liệu (file không đổi). Chỉ hiện cho chủ tài liệu. */
@Composable
fun EditDocumentDialog(
    document: Document,
    isBusy: Boolean,
    errorMessage: String?,
    onSave: (title: String, description: String, subject: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(document.title) }
    var description by remember { mutableStateOf(document.description) }
    var subject by remember { mutableStateOf(document.subject) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Sửa tài liệu") },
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
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Mô tả") },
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
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, description, subject) },
                enabled = !isBusy && title.isNotBlank(),
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Huỷ") }
        },
    )
}

/** Hộp thoại xác nhận xoá tài liệu. */
@Composable
fun DeleteDocumentDialog(
    title: String,
    isBusy: Boolean,
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Xoá tài liệu?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("\"$title\" sẽ bị xoá khỏi StudyHub và không khôi phục được.")
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBusy) {
                Text("Xoá", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Huỷ") }
        },
    )
}
