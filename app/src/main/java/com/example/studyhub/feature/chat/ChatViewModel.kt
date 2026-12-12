package com.example.studyhub.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhub.core.model.Chat
import com.example.studyhub.core.model.Message
import com.example.studyhub.feature.auth.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatListUiState(
    val chats: List<Chat> = emptyList(),
    val isLoading: Boolean = true,
    /** uid → tên hiển thị của người đối thoại (nạp dần, chưa có thì UI dùng chữ thay thế). */
    val names: Map<String, String> = emptyMap(),
    val isSending: Boolean = false,
    val errorMessage: String? = null,
)

class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val currentUser = authRepository.currentUser

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState: StateFlow<ChatListUiState> = _uiState.asStateFlow()

    /** uid đã (hoặc đang) được nạp tên, để không tải lặp. */
    private val requestedNames = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            chatRepository.observeChats().collect { chats ->
                _uiState.update { it.copy(chats = chats, isLoading = false) }
                val me = authRepository.currentUser.value?.id
                chats.forEach { chat -> Chat.otherMember(chat.id, me)?.let(::ensureName) }
            }
        }
    }

    fun observeMessages(chatId: String): Flow<List<Message>> =
        chatRepository.observeMessages(chatId)

    /** Nạp tên hiển thị của [uid] một lần; lỗi hoặc không có hồ sơ thì dùng "Người dùng". */
    fun ensureName(uid: String) {
        if (!requestedNames.add(uid)) return
        viewModelScope.launch {
            val name = try {
                authRepository.getUser(uid)?.displayName?.takeIf { it.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } ?: FALLBACK_NAME
            _uiState.update { it.copy(names = it.names + (uid to name)) }
        }
    }

    /** Gửi tin; [onSuccess] gọi sau khi gửi xong (để xoá ô nhập). Lỗi thì giữ nguyên nội dung. */
    fun sendMessage(chatId: String, text: String, onSuccess: () -> Unit) {
        if (_uiState.value.isSending) return
        _uiState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            chatRepository.sendMessage(chatId, text)
                .onSuccess { onSuccess() }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "Không gửi được tin nhắn") }
                }
            _uiState.update { it.copy(isSending = false) }
        }
    }

    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    companion object {
        const val FALLBACK_NAME = "Người dùng"
    }
}
