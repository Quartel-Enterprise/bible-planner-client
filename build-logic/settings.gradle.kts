/*
 * Why: without repositories here, the kotlin-dsl plugin's classpath (the Kotlin Gradle plugin and its dependencies)
 * resolved through the Gradle Plugin Portal alone, whose jars are only redirects to Maven Central. In CI the portal
 * once answered them as not found, Gradle cached that in the Gradle home the job saves, and every later build that
 * configured build-logic failed on it. Maven Central first serves them directly. pluginManagement has to come first.
 */
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        // Why: Maven Central sometimes answers 404 for artifacts it serves; Google's mirror of it is the fallback.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralMirror" }
    }
}

rootProject.name = "build-logic"

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        // Why: Maven Central sometimes answers 404 for artifacts it serves; Google's mirror of it is the fallback.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralMirror" }
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

include(":convention")
