package com.example.studyhub.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.studyhub.StudyHubApp
import com.example.studyhub.feature.ai.AiChatScreen
import com.example.studyhub.feature.auth.LoginScreen
import com.example.studyhub.feature.auth.ProfileScreen
import com.example.studyhub.feature.auth.RegisterScreen
import com.example.studyhub.feature.auth.UserProfileScreen
import com.example.studyhub.feature.chat.ChatListScreen
import com.example.studyhub.feature.chat.ChatScreen
import com.example.studyhub.feature.documents.DocumentDetailScreen
import com.example.studyhub.feature.documents.DocumentListScreen
import com.example.studyhub.feature.documents.DocumentUploadScreen
import com.example.studyhub.feature.forum.ForumScreen
import com.example.studyhub.feature.forum.PostQuestionScreen
import com.example.studyhub.feature.forum.QuestionDetailScreen
import kotlinx.coroutines.launch

/**
 * Cổng điều hướng gốc: chưa đăng nhập → chỉ mở Login/Register;
 * đăng nhập rồi → Scaffold + bottom bar 5 tab.
 */
@Composable
fun StudyHubRoot() {
    val app = LocalContext.current.applicationContext as StudyHubApp
    val user by app.container.authRepository.currentUser.collectAsStateWithLifecycle()

    if (user == null) {
        AuthNavHost()
    } else {
        MainScaffold()
    }
}

@Composable
private fun AuthNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(onNavigateToRegister = { navController.navigate(Routes.REGISTER) })
        }
        composable(Routes.REGISTER) {
            RegisterScreen(onBack = { navController.popBackStack() })
        }
    }
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.FORUM, "Diễn đàn", Icons.Rounded.Forum),
    TopLevelDestination(Routes.DOCUMENTS, "Tài liệu", Icons.Rounded.MenuBook),
    TopLevelDestination(Routes.AI, "Hỏi AI", Icons.Rounded.AutoAwesome),
    TopLevelDestination(Routes.CHAT, "Tin nhắn", Icons.AutoMirrored.Rounded.Chat),
    TopLevelDestination(Routes.PROFILE, "Cá nhân", Icons.Rounded.AccountCircle),
)

@Composable
private fun MainScaffold() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val app = LocalContext.current.applicationContext as StudyHubApp
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute in topLevelDestinations.map { it.route }) {
                NavigationBar {
                    topLevelDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.FORUM,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.FORUM) {
                ForumScreen(
                    onQuestionClick = { navController.navigate(Routes.questionDetail(it)) },
                    onPostClick = { navController.navigate(Routes.FORUM_POST) },
                )
            }
            composable(Routes.FORUM_POST) {
                PostQuestionScreen(
                    onPosted = { questionId ->
                        navController.navigate(Routes.questionDetail(questionId)) {
                            popUpTo(Routes.FORUM_POST) { inclusive = true }
                        }
                    },
                    onCancel = { navController.popBackStack() },
                )
            }
            composable(Routes.DOCUMENTS) {
                DocumentListScreen(
                    onDocumentClick = { navController.navigate(Routes.documentDetail(it)) },
                    onUploadClick = { navController.navigate(Routes.DOCUMENT_UPLOAD) },
                )
            }
            composable(Routes.DOCUMENT_UPLOAD) {
                DocumentUploadScreen(
                    onUploaded = { navController.popBackStack() },
                    onCancel = { navController.popBackStack() },
                )
            }
            composable(Routes.AI) { AiChatScreen() }
            composable(
                route = Routes.AI_DOCUMENT,
                arguments = listOf(navArgument("documentId") { type = NavType.StringType }),
            ) { entry ->
                AiChatScreen(initialDocumentId = entry.arguments?.getString("documentId"))
            }
            composable(Routes.CHAT) {
                ChatListScreen(onChatClick = { navController.navigate(Routes.chatDetail(it)) })
            }
            composable(Routes.PROFILE) { ProfileScreen() }

            composable(
                route = Routes.QUESTION_DETAIL,
                arguments = listOf(navArgument("questionId") { type = NavType.StringType }),
            ) { entry ->
                QuestionDetailScreen(
                    questionId = entry.arguments?.getString("questionId").orEmpty(),
                    onOpenUser = { navController.navigate(Routes.userProfile(it)) },
                    onDeleted = {
                        // Gọi cả khi bấm Xoá lẫn khi câu hỏi biến mất lúc đang xem: chỉ thoát và báo một lần.
                        if (navController.currentDestination?.route == Routes.QUESTION_DETAIL) {
                            navController.popBackStack()
                            scope.launch { snackbarHostState.showSnackbar("Câu hỏi đã bị xoá") }
                        }
                    },
                )
            }
            composable(
                route = Routes.DOCUMENT_DETAIL,
                arguments = listOf(navArgument("documentId") { type = NavType.StringType }),
            ) { entry ->
                DocumentDetailScreen(
                    documentId = entry.arguments?.getString("documentId").orEmpty(),
                    onOpenUser = { navController.navigate(Routes.userProfile(it)) },
                    onAskAi = { navController.navigate(Routes.aiDocument(it)) },
                    onDeleted = {
                        // Gọi cả khi bấm Xoá lẫn khi tài liệu biến mất lúc đang xem: chỉ thoát và báo một lần.
                        if (navController.currentDestination?.route == Routes.DOCUMENT_DETAIL) {
                            navController.popBackStack()
                            scope.launch { snackbarHostState.showSnackbar("Tài liệu đã bị xoá") }
                        }
                    },
                )
            }
            composable(
                route = Routes.USER_PROFILE,
                arguments = listOf(navArgument("userId") { type = NavType.StringType }),
            ) { entry ->
                UserProfileScreen(
                    userId = entry.arguments?.getString("userId").orEmpty(),
                    onMessageClick = { otherUserId ->
                        // Mở chat 1-1 từ hồ sơ người đăng bài
                        scope.launch {
                            app.container.chatRepository.openChatWith(otherUserId)
                                .onSuccess { chat -> navController.navigate(Routes.chatDetail(chat.id)) }
                                .onFailure { e ->
                                    snackbarHostState.showSnackbar(e.message ?: "Không mở được hội thoại")
                                }
                        }
                    },
                )
            }
            composable(
                route = Routes.CHAT_DETAIL,
                arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
            ) { entry ->
                ChatScreen(chatId = entry.arguments?.getString("chatId").orEmpty())
            }
        }
    }
}