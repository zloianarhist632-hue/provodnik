// Модуль :app — настройки Android-приложения «Проводник»
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // Compose-compiler 2.x: плагин версии Kotlin = версии компилятора Compose
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.provodnik.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.provodnik.app"
        minSdk = 29          // Android 10 — по решению: работает и на 10, и на 12+
        targetSdk = 35       // актуальный (Android 15)
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true          // сжимаем код (R8) — APK меньше
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true       // включаем Jetpack Compose
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    // Базовое окружение
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Compose UI + Material 3 (версии задаёт BOM)
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Расширенные иконки (Image, MusicNote, VideoLibrary, Description) — версии задаёт BOM
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Адаптивные размеры под планшеты и split-screen (ширина окна)
    implementation("androidx.compose.material3:material3-window-size-class")
}