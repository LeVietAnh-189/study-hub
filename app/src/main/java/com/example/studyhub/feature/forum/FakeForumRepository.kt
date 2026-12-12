package com.example.studyhub.feature.forum

import com.example.studyhub.core.data.SampleData
import com.example.studyhub.core.model.Answer
import com.example.studyhub.core.model.Question
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Fake forum: dữ liệu mẫu trong RAM, vote/accept cập nhật tại chỗ. */
class FakeForumRepository : ForumRepository {

    private val questions = MutableStateFlow(SampleData.questions)
    private val answers = MutableStateFlow(SampleData.answers)

    override fun observeQuestions(subject: String?): Flow<List<Question>> =
        questions.map { list -> if (subject == null) list else list.filter { it.subject == subject } }

    override fun observeQuestion(questionId: String): Flow<Question?> =
        questions.map { list -> list.find { it.id == questionId } }

    override fun observeAnswers(questionId: String): Flow<List<Answer>> =
        answers.map { list -> list.filter { it.questionId == questionId } }

    override suspend fun postQuestion(title: String, body: String, subject: String): Result<Question> {
        delay(200)
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Tiêu đề không được trống"))
        val question = Question(
            id = "q${System.currentTimeMillis()}",
            title = title,
            body = body,
            subject = subject,
            authorId = SampleData.CURRENT_USER_ID,
            authorName = SampleData.currentUser.displayName,
            createdAt = System.currentTimeMillis(),
        )
        questions.update { it + question }
        return Result.success(question)
    }

    override suspend fun postAnswer(questionId: String, body: String): Result<Answer> {
        delay(200)
        if (body.isBlank()) return Result.failure(IllegalArgumentException("Nội dung không được trống"))
        val answer = Answer(
            id = "a${System.currentTimeMillis()}",
            questionId = questionId,
            body = body,
            authorId = SampleData.CURRENT_USER_ID,
            authorName = SampleData.currentUser.displayName,
            createdAt = System.currentTimeMillis(),
        )
        answers.update { it + answer }
        questions.update { list ->
            list.map { if (it.id == questionId) it.copy(answerCount = it.answerCount + 1) else it }
        }
        return Result.success(answer)
    }

    override suspend fun voteQuestion(questionId: String, value: Int): Result<Unit> {
        questions.update { list ->
            list.map { if (it.id == questionId) it.copy(voteCount = it.voteCount + value) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun voteAnswer(questionId: String, answerId: String, value: Int): Result<Unit> {
        answers.update { list ->
            list.map { if (it.id == answerId) it.copy(voteCount = it.voteCount + value) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun acceptAnswer(questionId: String, answerId: String): Result<Unit> {
        questions.update { list ->
            list.map { if (it.id == questionId) it.copy(acceptedAnswerId = answerId) else it }
        }
        return Result.success(Unit)
    }
}