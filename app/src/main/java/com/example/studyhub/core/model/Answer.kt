package com.example.studyhub.core.model

/**
 * Firestore: `questions/{qid}/answers/{aid}`
 * Trường: body, authorId, authorName, createdAt (epoch millis), voteCount.
 * Đáp án đúng KHÔNG lưu cờ riêng: xác định qua Question.acceptedAnswerId.
 * Vote: `questions/{qid}/answers/{aid}/votes/{uid}` với value ∈ {-1, +1}.
 */
data class Answer(
    val id: String = "",
    val questionId: String = "",
    val body: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val createdAt: Long = 0L,
    val voteCount: Int = 0,
)