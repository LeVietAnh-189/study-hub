package com.example.studyhub.feature.auth

import android.app.Activity
import com.example.studyhub.core.data.SampleData
import com.example.studyhub.core.model.User
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Fake auth: đăng nhập bằng email/password bất kỳ (không rỗng), không cần Firebase.
 * Bắt đầu ở trạng thái CHƯA đăng nhập để demo luồng login.
 */
class FakeAuthRepository : AuthRepository {

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    override suspend fun login(email: String, password: String): Result<User> {
        delay(300)
        if (email.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Email và mật khẩu không được để trống"))
        }
        val user = SampleData.currentUser.copy(email = email)
        _currentUser.value = user
        return Result.success(user)
    }

    override suspend fun register(displayName: String, email: String, password: String): Result<User> {
        delay(300)
        if (displayName.isBlank() || email.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("Mật khẩu tối thiểu 6 ký tự, không bỏ trống tên/email"))
        }
        val user = SampleData.currentUser.copy(displayName = displayName, email = email)
        _currentUser.value = user
        return Result.success(user)
    }

    override suspend fun loginWithGoogle(activity: Activity): Result<User> {
        delay(300)
        return Result.failure(
            IllegalStateException("Đăng nhập Google chưa nối API — sẽ khả dụng khi cấu hình Google Sign-In.")
        )
    }

    override suspend fun logout() {
        _currentUser.value = null
    }

    override suspend fun updateProfile(displayName: String, bio: String): Result<User> {
        val current = _currentUser.value
            ?: return Result.failure(IllegalStateException("Chưa đăng nhập"))
        val updated = current.copy(displayName = displayName, bio = bio)
        _currentUser.value = updated
        return Result.success(updated)
    }

    override suspend fun getUser(id: String): User? = SampleData.users.find { it.id == id }
}