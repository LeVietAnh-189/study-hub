package com.example.studyhub.navigation

/** Route tập trung — 5 thành viên chỉ thêm route con, không sửa route của nhau. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"

    // 5 tab chính
    const val FORUM = "forum"
    const val DOCUMENTS = "documents"
    const val AI = "ai"
    const val CHAT = "chat"
    const val PROFILE = "profile"

    // Màn chi tiết
    const val QUESTION_DETAIL = "question/{questionId}"
    const val FORUM_POST = "forum_post"
    const val DOCUMENT_DETAIL = "document/{documentId}"
    const val DOCUMENT_UPLOAD = "document_upload"
    const val AI_DOCUMENT = "ai/{documentId}"
    const val USER_PROFILE = "user/{userId}"
    const val CHAT_DETAIL = "chat_detail/{chatId}"

    fun questionDetail(questionId: String) = "question/$questionId"
    fun documentDetail(documentId: String) = "document/$documentId"
    fun aiDocument(documentId: String) = "ai/$documentId"
    fun userProfile(userId: String) = "user/$userId"
    fun chatDetail(chatId: String) = "chat_detail/$chatId"
}