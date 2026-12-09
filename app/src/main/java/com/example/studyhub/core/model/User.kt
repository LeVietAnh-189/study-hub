package com.example.studyhub.core.model

/**
 * Firestore: `users/{uid}`
 * Trường: displayName, email, avatarUrl, bio, createdAt (epoch millis).
 * Yêu thích tài liệu: `users/{uid}/favorites/{documentId}` (doc rỗng, chỉ cần createdAt).
 *
 * Giá trị mặc định để Firestore `toObject<User>()` hoạt động.
 */
data class User(
    val id: String = "",
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    val createdAt: Long = 0L,
)