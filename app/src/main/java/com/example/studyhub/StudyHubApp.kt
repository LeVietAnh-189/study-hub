package com.example.studyhub

import android.app.Application
import com.example.studyhub.core.data.AppContainer
import com.example.studyhub.core.ui.theme.ThemeManager

/**
 * Application: khởi tạo DI container thủ công (AppContainer).
 * ViewModel lấy repository qua container, không dùng thư viện DI.
 */
class StudyHubApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ThemeManager.init(this)
    }
}