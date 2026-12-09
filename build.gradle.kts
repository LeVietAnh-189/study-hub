// AGP 9.x có built-in Kotlin: KHÔNG áp dụng plugin org.jetbrains.kotlin.android.
// Plugin compose compiler (kotlin.plugin.compose) khai báo ở đây để Gradle align KGP theo version đó.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.google.services) apply false
}