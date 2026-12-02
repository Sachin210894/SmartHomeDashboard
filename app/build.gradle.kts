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

    // Keep Java and Kotlin bytecode targets aligned. Gradle fails compilation
    // when Java defaults to 1.8 while Kotlin targets the JDK version (17).
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
