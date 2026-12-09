package com.example.studyhub.core.model

/**
 * Firestore: `questions/{qid}`
 * Trường: title, body, subject, authorId, authorName, createdAt (epoch millis),
 *         voteCount, answerCount (denormalized), acceptedAnswerId (null nếu chưa chọn).
 * Vote: `questions/{qid}/votes/{uid}` với trường value ∈ {-1, +1}.
 * Chỉ chủ câu hỏi được sửa acceptedAnswerId / xoá bài — xem firestore.rules.
 */
data class Question(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val subject: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val createdAt: Long = 0L,
    val voteCount: Int = 0,
    val answerCount: Int = 0,
    val acceptedAnswerId: String? = null,
)