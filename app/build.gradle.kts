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
        versionCode = 1000 + (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0)
        versionName = "0.3.8"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    signingConfigs {
        create("fixa") {
            storeFile = file("vbox.keystore")
            storePassword = "vboxkey123"
            keyAlias = "vbox"
            keyPassword = "vboxkey123"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("fixa") }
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
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:4.3")
}
