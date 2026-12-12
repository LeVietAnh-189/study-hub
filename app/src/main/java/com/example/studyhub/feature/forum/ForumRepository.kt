package com.example.studyhub.feature.forum

import com.example.studyhub.core.model.Answer
import com.example.studyhub.core.model.Question
import kotlinx.coroutines.flow.Flow

/**
 * Hợp đồng feature forum (thành viên 3).
 * Impl thật: Firestore `questions/{qid}` + subcollections answers/votes.
 * Vote: ghi `votes/{uid}` value ±1 rồi cập nhật voteCount (xem firestore.rules).
 * Chọn đáp án đúng: chỉ chủ câu hỏi cập nhật acceptedAnswerId.
 */
interface ForumRepository {
    /** subject = null → tất cả môn. */
    fun observeQuestions(subject: String?): Flow<List<Question>>
    fun observeQuestion(questionId: String): Flow<Question?>
    fun observeAnswers(questionId: String): Flow<List<Answer>>

    suspend fun postQuestion(title: String, body: String, subject: String): Result<Question>
    suspend fun postAnswer(questionId: String, body: String): Result<Answer>

    /** value ∈ {-1, +1}; gọi lại cùng value = bỏ vote (impl thật xử lý). */
    suspend fun voteQuestion(questionId: String, value: Int): Result<Unit>
    suspend fun voteAnswer(questionId: String, answerId: String, value: Int): Result<Unit>

    suspend fun acceptAnswer(questionId: String, answerId: String): Result<Unit>
}