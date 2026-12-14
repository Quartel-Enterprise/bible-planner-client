plugins {
    `kotlin-dsl`
}

repositories {
    google()
    mavenCentral()
    // Why: Maven Central sometimes answers 404 for artifacts it serves; Google's mirror of it is the fallback.
    maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralMirror" }
}
