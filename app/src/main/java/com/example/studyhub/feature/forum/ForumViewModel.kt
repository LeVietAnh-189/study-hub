package com.example.studyhub.feature.forum

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhub.core.model.Answer
import com.example.studyhub.core.model.Question
import com.example.studyhub.feature.auth.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ForumUiState(
    val questions: List<Question> = emptyList(),
    val subject: String? = null,
    val isLoading: Boolean = true,
    /** Đang gửi câu hỏi/trả lời — khoá nút để không bấm lặp. */
    val isPosting: Boolean = false,
    /** Lỗi thao tác (vote, chọn đáp án, đăng bài) — null = không lỗi. */
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ForumViewModel(
    private val forumRepository: ForumRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    val currentUser = authRepository.currentUser

    private val _uiState = MutableStateFlow(ForumUiState())
    val uiState: StateFlow<ForumUiState> = _uiState.asStateFlow()

    private val subjectFilter = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            subjectFilter
                .flatMapLatest { forumRepository.observeQuestions(it) }
                .collect { questions -> _uiState.update { it.copy(questions = questions, isLoading = false) } }
        }
    }

    fun onSubjectChange(subject: String?) {
        subjectFilter.value = subject
        _uiState.update { it.copy(subject = subject) }
    }

    fun observeQuestion(questionId: String): Flow<Question?> =
        forumRepository.observeQuestion(questionId)

    fun observeAnswers(questionId: String): Flow<List<Answer>> =
        forumRepository.observeAnswers(questionId)

    fun voteQuestion(questionId: String, value: Int) {
        viewModelScope.launch { forumRepository.voteQuestion(questionId, value).reportFailure("Không vote được") }
    }

    fun voteAnswer(questionId: String, answerId: String, value: Int) {
        viewModelScope.launch {
            forumRepository.voteAnswer(questionId, answerId, value).reportFailure("Không vote được")
        }
    }

    fun acceptAnswer(questionId: String, answerId: String) {
        viewModelScope.launch {
            forumRepository.acceptAnswer(questionId, answerId).reportFailure("Không chọn được đáp án đúng")
        }
    }

    /** Gửi trả lời; [onSuccess] gọi sau khi gửi xong (để xoá ô nhập). Lỗi thì giữ nguyên nội dung. */
    fun postAnswer(questionId: String, body: String, onSuccess: () -> Unit) {
        if (_uiState.value.isPosting) return
        _uiState.update { it.copy(isPosting = true) }
        viewModelScope.launch {
            forumRepository.postAnswer(questionId, body)
                .onSuccess { onSuccess() }
                .reportFailure("Không gửi được trả lời")
            _uiState.update { it.copy(isPosting = false) }
        }
    }

    /** Đăng câu hỏi mới; [onSuccess] gọi với id câu hỏi vừa tạo. */
    fun postQuestion(title: String, body: String, subject: String, onSuccess: (String) -> Unit) {
        if (_uiState.value.isPosting) return
        _uiState.update { it.copy(isPosting = true) }
        viewModelScope.launch {
            forumRepository.postQuestion(title, body, subject)
                .onSuccess { question -> onSuccess(question.id) }
                .reportFailure("Không đăng được câu hỏi")
            _uiState.update { it.copy(isPosting = false) }
        }
    }

    fun updateQuestion(questionId: String, title: String, body: String, subject: String, onSuccess: () -> Unit) {
        runExclusive("Không sửa được câu hỏi", onSuccess) {
            forumRepository.updateQuestion(questionId, title, body, subject)
        }
    }

    fun deleteQuestion(questionId: String, onSuccess: () -> Unit) {
        runExclusive("Không xoá được câu hỏi", onSuccess) { forumRepository.deleteQuestion(questionId) }
    }

    fun updateAnswer(questionId: String, answerId: String, body: String, onSuccess: () -> Unit) {
        runExclusive("Không sửa được trả lời", onSuccess) {
            forumRepository.updateAnswer(questionId, answerId, body)
        }
    }

    fun deleteAnswer(questionId: String, answerId: String, onSuccess: () -> Unit) {
        runExclusive("Không xoá được trả lời", onSuccess) { forumRepository.deleteAnswer(questionId, answerId) }
    }

    /** Chạy một thao tác ghi, khoá [ForumUiState.isPosting] trong lúc chạy để không bấm lặp. */
    private fun runExclusive(failureMessage: String, onSuccess: () -> Unit, action: suspend () -> Result<Unit>) {
        if (_uiState.value.isPosting) return
        _uiState.update { it.copy(isPosting = true) }
        viewModelScope.launch {
            action().onSuccess { onSuccess() }.reportFailure(failureMessage)
            _uiState.update { it.copy(isPosting = false) }
        }
    }

    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    private fun <T> Result<T>.reportFailure(fallback: String): Result<T> =
        onFailure { e -> _uiState.update { it.copy(errorMessage = e.message ?: fallback) } }
}
