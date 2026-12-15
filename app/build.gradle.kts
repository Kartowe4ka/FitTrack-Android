plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Токен выдаёт преподаватель; задаётся в домашнем ~/.gradle/gradle.properties
// FITTRACK_API_TOKEN=... (НЕ коммитить и НЕ отправлять вместе с проектом).
val localToken = providers.gradleProperty("FITTRACK_API_TOKEN").orElse("").get()
val quotedToken = "\"" + localToken.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "ru.fittrack.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ru.fittrack.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.8"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug { buildConfigField("String", "FITTRACK_API_TOKEN", quotedToken) }
        release {
            isMinifyEnabled = false
            buildConfigField("String", "FITTRACK_API_TOKEN", "\"\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.coroutines.android)
    implementation(libs.timber)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.tooling)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
}

// Экспорт Room-схемы для ревью и дальнейших миграций
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
