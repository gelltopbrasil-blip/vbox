plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.exp.vbox"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.exp.vbox"
        minSdk = 26
        // BlackBox precisa de targetSdk 28 no app hospedeiro (o Android novo bloqueia o motor se for maior)
        targetSdk = 28
        versionCode = 4
        versionName = "0.3.1"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlinOptions { jvmTarget = "21" }
    packaging { jniLibs { useLegacyPackaging = true } }
}
dependencies {
    implementation(project(":Bcore"))
}
