package com.example.studyhub.feature.auth

import android.app.Activity
import com.example.studyhub.core.model.User
import kotlinx.coroutines.flow.StateFlow

/**
 * Hợp đồng feature auth (thành viên 1).
 * Impl thật sẽ dùng Firebase Auth (email/password) + Firestore `users/{uid}`.
 */
interface AuthRepository {
    /** null = chưa đăng nhập. Navigation dựa vào đây để mở màn login. */
    val currentUser: StateFlow<User?>

    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(displayName: String, email: String, password: String): Result<User>
    suspend fun logout()

    /** Đăng nhập Google — impl thật sẽ nối Google Sign-In / Credential Manager. */
    suspend fun loginWithGoogle(activity: Activity): Result<User>
    suspend fun updateProfile(displayName: String, bio: String): Result<User>

    /** Xem hồ sơ người khác (mở chat từ hồ sơ người đăng bài). */
    suspend fun getUser(id: String): User?
}