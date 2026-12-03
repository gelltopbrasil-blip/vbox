pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositories { google(); mavenCentral(); maven("https://jitpack.io") }
    // os módulos do blackbox podem usar o catálogo "libs" dele
    if (file("blackbox/gradle/libs.versions.toml").exists()) {
        versionCatalogs { create("libs") { from(files("blackbox/gradle/libs.versions.toml")) } }
    }
}
rootProject.name = "vbox"
include(":app", ":Bcore", ":black-reflection", ":compiler")
project(":Bcore").projectDir = file("blackbox/Bcore")
project(":black-reflection").projectDir = file("blackbox/black-reflection")
project(":compiler").projectDir = file("blackbox/compiler")
