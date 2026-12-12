package com.example.studyhub.feature.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhub.core.model.Document
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DocumentsUiState(
    val documents: List<Document> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val subject: String? = null,
    val query: String = "",
    val isLoading: Boolean = true,
    /** Lỗi thao tác (vd lưu yêu thích) — null = không lỗi. */
    val errorMessage: String? = null,
    /** Đang sửa/xoá tài liệu — khoá nút để không bấm lặp. */
    val isBusy: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentsViewModel(private val documentRepository: DocumentRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DocumentsUiState())
    val uiState: StateFlow<DocumentsUiState> = _uiState.asStateFlow()

    private val subjectFilter = MutableStateFlow<String?>(null)

    private val _selectedDocument = MutableStateFlow<Document?>(null)
    val selectedDocument: StateFlow<Document?> = _selectedDocument.asStateFlow()

    private var documentJob: Job? = null
    private var observedId: String? = null

    init {
        viewModelScope.launch {
            subjectFilter
                .flatMapLatest { documentRepository.observeDocuments(it) }
                .collect { docs -> _uiState.update { it.copy(documents = docs, isLoading = false) } }
        }
        viewModelScope.launch {
            documentRepository.observeFavorites().collect { favorites ->
                _uiState.update { it.copy(favoriteIds = favorites.map { doc -> doc.id }.toSet()) }
            }
        }
    }

    fun onSubjectChange(subject: String?) {
        subjectFilter.value = subject
        _uiState.update { it.copy(subject = subject) }
    }

    fun onQueryChange(query: String) = _uiState.update { it.copy(query = query) }

    fun toggleFavorite(documentId: String) {
        viewModelScope.launch {
            documentRepository.toggleFavorite(documentId).onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.message ?: "Không lưu được yêu thích") }
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    /**
     * Theo dõi realtime tài liệu [id]; phát null nếu tài liệu không tồn tại hoặc bị xoá.
     * Gọi lại với cùng id (vd sau khi xoay màn hình) thì giữ nguyên luồng đang chạy.
     */
    fun loadDocument(id: String) {
        if (id == observedId) return
        observedId = id
        documentJob?.cancel()
        documentJob = viewModelScope.launch {
            documentRepository.observeDocument(id).collect { _selectedDocument.value = it }
        }
    }

    /** Sửa tài liệu đang xem; [onSuccess] gọi sau khi lưu xong (để đóng hộp thoại). */
    fun updateDocument(title: String, description: String, subject: String, onSuccess: () -> Unit) {
        val id = _selectedDocument.value?.id ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            documentRepository.updateDocument(id, title, description, subject)
                .onSuccess {
                    // Tài liệu mới tự cập nhật qua observeDocument.
                    _uiState.update { it.copy(isBusy = false) }
                    onSuccess()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = e.message ?: "Không sửa được tài liệu") }
                }
        }
    }

    /** Xoá tài liệu đang xem; [onSuccess] gọi sau khi xoá xong (để thoát màn chi tiết). */
    fun deleteDocument(onSuccess: () -> Unit) {
        val id = _selectedDocument.value?.id ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            documentRepository.deleteDocument(id)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false) }
                    onSuccess()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = e.message ?: "Không xoá được tài liệu") }
                }
        }
    }
}
