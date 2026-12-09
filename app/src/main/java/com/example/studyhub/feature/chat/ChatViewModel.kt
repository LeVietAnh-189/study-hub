package com.example.studyhub.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhub.core.model.Chat
import com.example.studyhub.core.model.Message
import com.example.studyhub.feature.auth.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatListUiState(
    val chats: List<Chat> = emptyList(),
    val isLoading: Boolean = true,
)

class ChatViewModel(
    private val chatRepository: ChatRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    val currentUser = authRepository.currentUser

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState: StateFlow<ChatListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            chatRepository.observeChats().collect { chats ->
                _uiState.update { it.copy(chats = chats, isLoading = false) }
            }
        }
    }

    fun observeMessages(chatId: String): Flow<List<Message>> =
        chatRepository.observeMessages(chatId)

    fun sendMessage(chatId: String, text: String) {
        viewModelScope.launch { chatRepository.sendMessage(chatId, text) }
    }
}