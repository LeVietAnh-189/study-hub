package com.example.studyhub.core.data

import android.content.Context
import com.example.studyhub.feature.ai.AiRepository
import com.example.studyhub.feature.ai.FirebaseAiRepository
import com.example.studyhub.feature.auth.AuthRepository
import com.example.studyhub.feature.auth.FirebaseAuthRepository
import com.example.studyhub.feature.chat.ChatRepository
import com.example.studyhub.feature.chat.FirestoreChatRepository
import com.example.studyhub.feature.documents.DocumentRepository
import com.example.studyhub.feature.documents.FirestoreDocumentRepository
import com.example.studyhub.feature.forum.FirestoreForumRepository
import com.example.studyhub.feature.forum.ForumRepository

/**
 * DI thủ công: một container duy nhất trong [com.example.studyhub.StudyHubApp].
 * Mọi feature đã nối thật: Auth, documents, forum, chat (Firestore), storage (Cloudinary), AI (Gemini).
 * Các bản Fake*Repository giữ lại để dựng/chạy thử khi chưa có Firebase.
 */
class AppContainer(private val context: Context) {

    val storageRepository: StorageRepository by lazy { CloudinaryStorageRepository(context) }

    val authRepository: AuthRepository by lazy { FirebaseAuthRepository() }

    val documentRepository: DocumentRepository by lazy { FirestoreDocumentRepository(authRepository, storageRepository) }

    val forumRepository: ForumRepository by lazy { FirestoreForumRepository(authRepository) }

    val aiRepository: AiRepository by lazy { FirebaseAiRepository(authRepository, documentRepository) }

    val chatRepository: ChatRepository by lazy { FirestoreChatRepository(authRepository) }
}