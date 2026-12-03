import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.libuy.osshub"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.libuy.osshub"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        // 单仓库：数据与 App 同一仓库
        buildConfigField(
            "String",
            "INDEX_URLS",
            "\"https://cdn.jsdelivr.net/gh/buyili/oss-hub@main/projects.json," +
            "https://raw.githubusercontent.com/buyili/oss-hub/main/projects.json\""
        )
        buildConfigField("String", "REPO_OWNER", "\"buyili\"")
        buildConfigField("String", "REPO_NAME", "\"oss-hub\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
}
