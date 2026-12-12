package com.example.studyhub.feature.forum

import com.example.studyhub.core.data.attempt
import com.example.studyhub.core.data.snapshotFlow
import com.example.studyhub.core.model.Answer
import com.example.studyhub.core.model.Question
import com.example.studyhub.feature.auth.AuthRepository
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Diễn đàn thật: Firestore `questions/{qid}`, `questions/{qid}/answers/{aid}` và
 * `.../votes/{uid}` (value ±1). Bộ đếm voteCount/answerCount là dữ liệu denormalized,
 * luôn cập nhật cùng lúc với việc ghi vote/trả lời (transaction / batch) theo firestore.rules.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreForumRepository(
    private val authRepository: AuthRepository,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ForumRepository {

    private val questions get() = firestore.collection(COL_QUESTIONS)

    private fun currentUid(): Flow<String?> = authRepository.currentUser.map { it?.id }

    override fun observeQuestions(subject: String?): Flow<List<Question>> =
        currentUid().flatMapLatest { uid ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                val query: Query = if (subject == null) questions else questions.whereEqualTo("subject", subject)
                query.snapshotFlow(emptyList()) { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> doc.toObject(Question::class.java)?.copy(id = doc.id) }
                        .sortedByDescending { it.createdAt }
                }
            }
        }

    override fun observeQuestion(questionId: String): Flow<Question?> =
        currentUid().flatMapLatest { uid ->
            if (uid == null) {
                flowOf(null)
            } else {
                questions.document(questionId).snapshotFlow<Question?>(null) { snapshot ->
                    snapshot.toObject(Question::class.java)?.copy(id = snapshot.id)
                }
            }
        }

    override fun observeAnswers(questionId: String): Flow<List<Answer>> =
        currentUid().flatMapLatest { uid ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                questions.document(questionId).collection(COL_ANSWERS).snapshotFlow(emptyList()) { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(Answer::class.java)?.copy(id = doc.id, questionId = questionId)
                        }
                        .sortedBy { it.createdAt }
                }
            }
        }

    override suspend fun postQuestion(title: String, body: String, subject: String): Result<Question> = attempt {
        require(title.isNotBlank()) { "Tiêu đề không được trống" }
        val user = requireUser()
        val ref = questions.document()
        val question = Question(
            id = ref.id,
            title = title.trim(),
            body = body.trim(),
            subject = subject,
            authorId = user.id,
            authorName = user.displayName,
            createdAt = System.currentTimeMillis(),
        )
        ref.set(question).await()
        question
    }

    override suspend fun postAnswer(questionId: String, body: String): Result<Answer> = attempt {
        require(body.isNotBlank()) { "Nội dung không được trống" }
        val user = requireUser()
        val questionRef = questions.document(questionId)
        val answerRef = questionRef.collection(COL_ANSWERS).document()
        val answer = Answer(
            id = answerRef.id,
            questionId = questionId,
            body = body.trim(),
            authorId = user.id,
            authorName = user.displayName,
            createdAt = System.currentTimeMillis(),
        )
        firestore.runBatch { batch ->
            batch.set(answerRef, answer)
            batch.update(questionRef, "answerCount", FieldValue.increment(1))
        }.await()
        answer
    }

    override suspend fun voteQuestion(questionId: String, value: Int): Result<Unit> = attempt {
        vote(questions.document(questionId), value)
    }

    override suspend fun voteAnswer(questionId: String, answerId: String, value: Int): Result<Unit> = attempt {
        vote(questions.document(questionId).collection(COL_ANSWERS).document(answerId), value)
    }

    override suspend fun acceptAnswer(questionId: String, answerId: String): Result<Unit> = attempt {
        questions.document(questionId).update("acceptedAnswerId", answerId).await()
    }

    override suspend fun updateQuestion(
        questionId: String,
        title: String,
        body: String,
        subject: String,
    ): Result<Unit> = attempt {
        require(title.isNotBlank()) { "Tiêu đề không được trống" }
        questions.document(questionId).update(
            mapOf("title" to title.trim(), "body" to body.trim(), "subject" to subject),
        ).await()
    }

    /**
     * Xoá câu hỏi cùng toàn bộ trả lời và vote con (Firestore không tự xoá subcollection).
     * Xoá con trước, document câu hỏi sau cùng: rules cần câu hỏi còn tồn tại để xác nhận chủ bài.
     * Không atomic: nếu lỗi giữa chừng, câu hỏi vẫn còn và gọi lại sẽ xoá nốt phần còn lại.
     * Chạy trong [NonCancellable] để rời màn hình (ViewModel bị huỷ) không làm xoá dở dang.
     */
    override suspend fun deleteQuestion(questionId: String): Result<Unit> = attempt {
        withContext(NonCancellable) {
            val questionRef = questions.document(questionId)
            val authorId = questionRef.get().await().getString("authorId")
                ?: throw IllegalStateException("Câu hỏi không còn tồn tại")
            // Kiểm tra trước để người khác không xoá dở dang phần con do chính họ viết rồi mới bị từ chối.
            check(authorId == requireUser().id) { "Chỉ chủ câu hỏi mới xoá được" }

            val children = ArrayList<DocumentReference>()
            for (answer in questionRef.collection(COL_ANSWERS).get().await().documents) {
                answer.reference.collection(COL_VOTES).get().await().documents.mapTo(children) { it.reference }
                children += answer.reference
            }
            questionRef.collection(COL_VOTES).get().await().documents.mapTo(children) { it.reference }

            for (chunk in children.chunked(MAX_BATCH_OPS)) {
                firestore.runBatch { batch -> chunk.forEach { batch.delete(it) } }.await()
            }
            questionRef.delete().await()
        }
    }

    override suspend fun updateAnswer(questionId: String, answerId: String, body: String): Result<Unit> = attempt {
        require(body.isNotBlank()) { "Nội dung không được trống" }
        questions.document(questionId).collection(COL_ANSWERS).document(answerId)
            .update("body", body.trim()).await()
    }

    override suspend fun deleteAnswer(questionId: String, answerId: String): Result<Unit> = attempt {
        val questionRef = questions.document(questionId)
        val accepted = questionRef.get().await().getString("acceptedAnswerId")
        check(accepted != answerId) { "Không xoá được trả lời đang là đáp án đúng" }
        firestore.runBatch { batch ->
            batch.delete(questionRef.collection(COL_ANSWERS).document(answerId))
            batch.update(questionRef, "answerCount", FieldValue.increment(-1))
        }.await()
    }

    /**
     * Ghi `votes/{uid}` và chỉnh `voteCount` trong một transaction.
     * Vote lại cùng giá trị = bỏ vote; đổi phe thì voteCount đổi 2.
     */
    private suspend fun vote(target: DocumentReference, value: Int) {
        require(value == 1 || value == -1) { "Giá trị vote phải là +1 hoặc -1" }
        val voteRef = target.collection(COL_VOTES).document(requireUser().id)
        firestore.runTransaction { tx ->
            if (!tx.get(target).exists()) throw IllegalStateException("Nội dung không còn tồn tại")
            val existing = tx.get(voteRef).getLong("value")?.toInt()
            val delta: Int
            if (existing == value) {
                tx.delete(voteRef)
                delta = -value
            } else {
                tx.set(voteRef, mapOf("value" to value))
                delta = value - (existing ?: 0)
            }
            tx.update(target, "voteCount", FieldValue.increment(delta.toLong()))
        }.await()
    }

    private fun requireUser() =
        authRepository.currentUser.value ?: throw IllegalStateException("Bạn cần đăng nhập để dùng diễn đàn")

    private companion object {
        const val COL_QUESTIONS = "questions"
        const val COL_ANSWERS = "answers"
        const val COL_VOTES = "votes"
        // Rules gọi get() tối đa 1 lần cho mỗi thao tác xoá, và một batch chỉ được tối đa 20 lần truy cập tài liệu.
        const val MAX_BATCH_OPS = 20
    }
}
