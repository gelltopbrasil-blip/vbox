plugins {
    id("com.android.application") version "8.7.3" apply false
    id("com.android.library") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}

// Variáveis que o módulo Bcore (BlackBox) lê de rootProject.ext
extra["compileSdkVersion"] = 35
extra["targetSdkVersion"] = 28
extra["minSdk"] = 21
extra["versionCode"] = 400
extra["versionName"] = "4.0.0"
extra["xVersion"] = "1.1.0"
extra["hiddenApiBypass"] = "4.3"
