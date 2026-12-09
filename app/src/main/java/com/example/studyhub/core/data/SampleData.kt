package com.example.studyhub.core.data

import com.example.studyhub.core.model.AiChat
import com.example.studyhub.core.model.AiMessage
import com.example.studyhub.core.model.Answer
import com.example.studyhub.core.model.Chat
import com.example.studyhub.core.model.Document
import com.example.studyhub.core.model.Message
import com.example.studyhub.core.model.Question
import com.example.studyhub.core.model.User

/**
 * Dữ liệu mẫu cho toàn bộ bản fake — 5 thành viên code song song không chờ nhau.
 * Khi nối Firebase thật, xóa dần việc dùng object này trong các Fake*Repository.
 */
object SampleData {
    const val CURRENT_USER_ID = "u1"

    val currentUser = User(
        id = "u1",
        displayName = "Nguyễn Văn A",
        email = "a@studyhub.dev",
        bio = "Sinh viên CNTT năm 3",
        createdAt = 1735689600000L,
    )

    val users = listOf(
        currentUser,
        User("u2", "Trần Thị B", "b@studyhub.dev", bio = "Thích Toán và Lý", createdAt = 1735689600000L),
        User("u3", "Lê Văn C", "c@studyhub.dev", bio = "Android developer", createdAt = 1735689600000L),
    )

    val documents = listOf(
        Document(
            id = "d1",
            title = "Giáo trình Toán cao cấp A1",
            description = "Tài liệu ôn thi tích phân và đạo hàm.",
            subject = "Toán cao cấp",
            ownerId = "u2",
            ownerName = "Trần Thị B",
            fileUrl = "https://res.cloudinary.com/demo/raw/upload/sample.pdf",
            publicId = "studyhub/documents/sample",
            fileType = Document.FILE_TYPE_PDF,
            createdAt = 1735776000000L,
        ),
        Document(
            id = "d2",
            title = "Slide Lập trình Android - Compose",
            description = "Bài giảng Jetpack Compose cơ bản.",
            subject = "Lập trình Android",
            ownerId = "u3",
            ownerName = "Lê Văn C",
            fileUrl = "https://res.cloudinary.com/demo/raw/upload/sample.pdf",
            publicId = "studyhub/documents/sample2",
            fileType = Document.FILE_TYPE_PDF,
            createdAt = 1735862400000L,
        ),
        Document(
            id = "d3",
            title = "Đề cương Vật lý đại cương",
            description = "Tóm tắt công thức chương 1-5.",
            subject = "Vật lý đại cương",
            ownerId = "u1",
            ownerName = "Nguyễn Văn A",
            fileUrl = "https://res.cloudinary.com/demo/image/upload/sample.jpg",
            publicId = "studyhub/documents/sample3",
            fileType = Document.FILE_TYPE_IMAGE,
            createdAt = 1735948800000L,
        ),
    )

    val questions = listOf(
        Question(
            id = "q1",
            title = "Cách tính tích phân từng phần?",
            body = "Mình chưa hiểu cách chọn u và dv trong tích phân từng phần, mọi người giải thích giúp.",
            subject = "Toán cao cấp",
            authorId = "u2",
            authorName = "Trần Thị B",
            createdAt = 1736035200000L,
            voteCount = 3,
            answerCount = 2,
            acceptedAnswerId = "a1",
        ),
        Question(
            id = "q2",
            title = "StateFlow khác LiveData chỗ nào?",
            body = "Khi nào nên dùng StateFlow thay LiveData trong MVVM?",
            subject = "Lập trình Android",
            authorId = "u3",
            authorName = "Lê Văn C",
            createdAt = 1736121600000L,
            voteCount = 1,
            answerCount = 1,
        ),
    )

    val answers = listOf(
        Answer("a1", "q1", "Chọn u theo ưu tiên LIATE (Log, Inverse trig, Algebraic, Trig, Exponential).", "u3", "Lê Văn C", 1736038800000L, voteCount = 2),
        Answer("a2", "q1", "Bạn xem thêm ví dụ trong giáo trình Toán A1 chương 3 nhé.", "u1", "Nguyễn Văn A", 1736042400000L, voteCount = 0),
        Answer("a3", "q2", "StateFlow là flow nóng, luôn có giá trị hiện tại và hỗ trợ coroutines tốt hơn.", "u1", "Nguyễn Văn A", 1736125200000L, voteCount = 1),
    )

    val aiChats = listOf(
        AiChat("ac1", "u1", "d1", "Hỏi đáp Toán cao cấp A1", 1736208000000L),
    )

    val aiMessages = listOf(
        AiMessage("am1", "ac1", AiMessage.ROLE_USER, "Tích phân từng phần là gì?", 1736208060000L),
        AiMessage("am2", "ac1", AiMessage.ROLE_MODEL, "[Câu trả lời mẫu] Tích phân từng phần dựa trên công thức ∫u dv = uv − ∫v du...", 1736208120000L),
    )

    val chats = listOf(
        Chat("u1_u2", listOf("u1", "u2"), "Bạn ơi cho mình hỏi tài liệu Toán...", "u2", 1736294400000L),
    )

    val messages = listOf(
        Message("m1", "u1_u2", "u2", "Bạn ơi cho mình hỏi tài liệu Toán...", 1736294400000L),
        Message("m2", "u1_u2", "u1", "Ừ bạn hỏi đi, mình có giáo trình A1.", 1736294460000L),
    )
}