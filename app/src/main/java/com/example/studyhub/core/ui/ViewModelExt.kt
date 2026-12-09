package com.example.studyhub.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.studyhub.StudyHubApp
import com.example.studyhub.core.data.AppContainer

/**
 * Tạo ViewModel với repository lấy từ AppContainer (DI thủ công).
 * Dùng trong Screen: `val vm: ForumViewModel = studyHubViewModel { ForumViewModel(it.forumRepository) }`
 */
@Composable
inline fun <reified VM : ViewModel> studyHubViewModel(crossinline create: (AppContainer) -> VM): VM {
    val app = LocalContext.current.applicationContext as StudyHubApp
    return viewModel(factory = viewModelFactory { initializer { create(app.container) } })
}