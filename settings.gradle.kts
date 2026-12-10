pluginManagement {
    repositories {
        // Google's Maven Central mirror: avoids HTTP 429 Too Many Requests from Maven Central on CI
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        gradlePluginPortal()
    }
}

rootProject.name = "pickrr"
