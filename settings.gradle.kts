pluginManagement {
    repositories {
        google()
        // Google's mirror of Maven Central first: the canonical host rate-limits shared
        // CI IPs (HTTP 429), and a transient limit must not fail the build.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}

rootProject.name = "SADA"
include(":app")
