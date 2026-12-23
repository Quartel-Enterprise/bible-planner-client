plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.kover.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kotlinMultiplatform") {
            id = "bibleplanner.kotlin.multiplatform"
            implementationClass = "KotlinMultiplatformConventionPlugin"
        }
        register("kotlinMultiplatformWatchos") {
            id = "bibleplanner.kotlin.multiplatform.watchos"
            implementationClass = "WatchosConventionPlugin"
        }
        register("bundledFiles") {
            id = "bibleplanner.kotlin.bundledFiles"
            implementationClass = "BundledFilesConventionPlugin"
        }
        register("bundledStrings") {
            id = "bibleplanner.kotlin.bundledStrings"
            implementationClass = "BundledStringsConventionPlugin"
        }
        register("androidCompose") {
            id = "bibleplanner.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
    }
}
