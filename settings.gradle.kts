pluginManagement {
    repositories {
        // Mirror của Maven Central (Google): tránh lỗi 429 Too Many Requests của Maven Central trên CI
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        gradlePluginPortal()
    }
}

rootProject.name = "pickrr"
