plugins {
    `kotlin-dsl`
}

repositories {
    google()
    mavenCentral()
    // Why: Maven Central sometimes answers 404 for artifacts it serves; Google's mirror of it is the fallback.
    maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralMirror" }
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.kover.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kotlinMultiplatform") {
            id = "bibleplanner.kotlin.multiplatform"
            implementationClass = "KotlinMultiplatformConventionPlugin"
        }
        register("composeMultiplatform") {
            id = "bibleplanner.kotlin.composeMultiplatform"
            implementationClass = "ComposeMultiplatformConventionPlugin"
        }
        register("androidCompose") {
            id = "bibleplanner.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
    }
}
