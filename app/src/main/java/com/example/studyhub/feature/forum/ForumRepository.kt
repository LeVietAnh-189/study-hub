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

    /** Sửa câu hỏi của chính mình (rules chỉ cho chủ bài). */
    suspend fun updateQuestion(questionId: String, title: String, body: String, subject: String): Result<Unit>

    /** Xoá câu hỏi của chính mình. Các trả lời/vote con không bị xoá nhưng không còn truy cập được qua câu hỏi. */
    suspend fun deleteQuestion(questionId: String): Result<Unit>

    /** Sửa trả lời của chính mình. */
    suspend fun updateAnswer(questionId: String, answerId: String, body: String): Result<Unit>

    /** Xoá trả lời của chính mình và giảm answerCount; trả lời đang là đáp án đúng thì không xoá được. */
    suspend fun deleteAnswer(questionId: String, answerId: String): Result<Unit>
}