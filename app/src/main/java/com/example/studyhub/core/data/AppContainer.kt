package com.example.studyhub.core.data

import android.content.Context
import com.example.studyhub.feature.ai.AiRepository
import com.example.studyhub.feature.ai.FakeAiRepository
import com.example.studyhub.feature.auth.AuthRepository
import com.example.studyhub.feature.auth.FirebaseAuthRepository
import com.example.studyhub.feature.chat.ChatRepository
import com.example.studyhub.feature.chat.FakeChatRepository
import com.example.studyhub.feature.documents.DocumentRepository
import com.example.studyhub.feature.documents.FakeDocumentRepository
import com.example.studyhub.feature.forum.FakeForumRepository
import com.example.studyhub.feature.forum.ForumRepository

/**
 * DI thủ công: một container duy nhất trong [com.example.studyhub.StudyHubApp].
 * Auth đã nối Firebase thật; các feature còn lại mặc định FAKE để code song song không chờ nhau.
 * Khi làm nghiệp vụ thật: thay từng Fake bằng impl Firebase/Cloudinary, giữ nguyên interface.
 */
class AppContainer(context: Context) {

    val storageRepository: StorageRepository by lazy {
        // Đã cấu hình Cloudinary trong local.properties thì đổi sang:
        // CloudinaryStorageRepository(context)
        FakeStorageRepository()
    }

    val authRepository: AuthRepository by lazy { FirebaseAuthRepository() }

    val documentRepository: DocumentRepository by lazy { FakeDocumentRepository(storageRepository) }

    val forumRepository: ForumRepository by lazy { FakeForumRepository() }

    val aiRepository: AiRepository by lazy { FakeAiRepository() }

    val chatRepository: ChatRepository by lazy { FakeChatRepository() }
}