package com.example.studyhub.feature.documents

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** File người dùng đã chọn: [fileType] là `Document.FILE_TYPE_PDF` hoặc `Document.FILE_TYPE_IMAGE`. */
data class PickedFile(
    val uri: Uri,
    val name: String,
    val fileType: String,
)

data class DocumentUploadUiState(
    val title: String = "",
    val description: String = "",
    val subject: String? = null,
    val file: PickedFile? = null,
    val isUploading: Boolean = false,
    val errorMessage: String? = null,
    /** Có giá trị khi upload xong → màn hình tự đóng. */
    val uploadedDocumentId: String? = null,
) {
    val canSubmit: Boolean
        get() = !isUploading && title.isNotBlank() && subject != null && file != null
}

class DocumentUploadViewModel(private val documentRepository: DocumentRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DocumentUploadUiState())
    val uiState: StateFlow<DocumentUploadUiState> = _uiState.asStateFlow()

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value) }

    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }

    fun onSubjectChange(value: String) = _uiState.update { it.copy(subject = value) }

    fun onFilePicked(file: PickedFile) = _uiState.update { it.copy(file = file) }

    fun showError(message: String) = _uiState.update { it.copy(errorMessage = message) }

    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    fun submit() {
        val state = _uiState.value
        val file = state.file ?: return
        val subject = state.subject ?: return
        if (!state.canSubmit) return
        _uiState.update { it.copy(isUploading = true, errorMessage = null) }
        viewModelScope.launch {
            documentRepository.upload(state.title, state.description, subject, file.uri, file.fileType)
                .onSuccess { document ->
                    _uiState.update { it.copy(isUploading = false, uploadedDocumentId = document.id) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isUploading = false, errorMessage = e.message ?: "Đăng tài liệu thất bại")
                    }
                }
        }
    }
}
