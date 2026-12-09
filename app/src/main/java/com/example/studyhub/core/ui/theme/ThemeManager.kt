package com.example.studyhub.core.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Trạng thái sáng/tối toàn app, lưu SharedPreferences để giữ qua các lần mở lại.
 * Mặc định: tối (navy). Nút gạt ở màn Cá nhân gọi [setDark].
 */
object ThemeManager {
    private const val PREFS = "studyhub_ui"
    private const val KEY_DARK = "dark_theme"

    private lateinit var appContext: Context

    private val _isDark = MutableStateFlow(true)
    val isDark: StateFlow<Boolean> = _isDark.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        _isDark.value = appContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK, true)
    }

    fun setDark(value: Boolean) {
        _isDark.value = value
        appContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK, value)
            .apply()
    }
}