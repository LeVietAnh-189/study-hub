package com.example.studyhub.feature.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhub.core.model.AiChat
import com.example.studyhub.core.model.AiMessage
import com.example.studyhub.core.model.Document
import com.example.studyhub.feature.documents.DocumentRepository
import com.example.studyhub.feature.forum.ForumRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiUiState(
    val documents: List<Document> = emptyList(),
    val sessions: List<AiChat> = emptyList(),
    val selectedDocumentId: String? = null,
    val activeChatId: String? = null,
    val messages: List<AiMessage> = emptyList(),
    val input: String = "",
    val isSending: Boolean = false,
    /** Thông báo sau khi đăng câu hỏi sang forum (null = chưa có). */
    val forumPostMessage: String? = null,
    /** Lỗi tạo phiên / gửi câu hỏi (null = không lỗi). */
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModel(
    private val aiRepository: AiRepository,
    documentRepository: DocumentRepository,
    private val forumRepository: ForumRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val activeChatId = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            documentRepository.observeDocuments(null).collect { docs ->
                _uiState.update { it.copy(documents = docs) }
            }
        }
        viewModelScope.launch {
            aiRepository.observeSessions().collect { sessions ->
                _uiState.update { it.copy(sessions = sessions) }
            }
        }
        viewModelScope.launch {
            activeChatId
                .flatMapLatest { chatId ->
                    if (chatId == null) flowOf(emptyList()) else aiRepository.observeMessages(chatId)
                }
                .collect { messages -> _uiState.update { it.copy(messages = messages) } }
        }
    }

    /** Chọn tài liệu → mở phiên chat mới trên tài liệu đó. */
    fun selectDocument(documentId: String) {
        val document = _uiState.value.documents.find { it.id == documentId } ?: return
        viewModelScope.launch {
            aiRepository.createSession(documentId, "Hỏi đáp ${document.title}")
                .onSuccess { session ->
                    activeChatId.value = session.id
                    _uiState.update {
                        it.copy(selectedDocumentId = documentId, activeChatId = session.id)
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "Không tạo được phiên chat") }
                }
        }
    }

    fun onInputChange(value: String) = _uiState.update { it.copy(input = value) }

    fun send() {
        val state = _uiState.value
        val chatId = state.activeChatId ?: return
        if (state.input.isBlank() || state.isSending) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true) }
            aiRepository.ask(chatId, state.input)
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "AI không trả lời được") }
                }
            _uiState.update { it.copy(isSending = false, input = "") }
        }
    }

    /** Đăng câu hỏi gần nhất sang diễn đàn (chuyển tiếp sang feature forum). */
    fun postLastQuestionToForum() {
        val state = _uiState.value
        val lastUserMessage = state.messages.lastOrNull { it.role == AiMessage.ROLE_USER } ?: return
        val subject = state.documents.find { it.id == state.selectedDocumentId }?.subject ?: ""
        viewModelScope.launch {
            val result = forumRepository.postQuestion(
                title = lastUserMessage.content.take(80),
                body = lastUserMessage.content,
                subject = subject,
            )
            _uiState.update {
                it.copy(
                    forumPostMessage = if (result.isSuccess) "Đã đăng câu hỏi sang diễn đàn"
                    else result.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun clearForumPostMessage() = _uiState.update { it.copy(forumPostMessage = null) }

    fun clearError() = _uiState.update { it.copy(errorMessage = null) }
}