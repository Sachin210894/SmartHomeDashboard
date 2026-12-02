plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.sachin.smarthomedashboard"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.sachin.smarthomedashboard"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
