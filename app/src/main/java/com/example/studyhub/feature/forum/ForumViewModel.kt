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
        viewModelScope.launch { forumRepository.voteQuestion(questionId, value) }
    }

    fun voteAnswer(questionId: String, answerId: String, value: Int) {
        viewModelScope.launch { forumRepository.voteAnswer(questionId, answerId, value) }
    }

    fun acceptAnswer(questionId: String, answerId: String) {
        viewModelScope.launch { forumRepository.acceptAnswer(questionId, answerId) }
    }

    fun postAnswer(questionId: String, body: String) {
        viewModelScope.launch { forumRepository.postAnswer(questionId, body) }
    }
}