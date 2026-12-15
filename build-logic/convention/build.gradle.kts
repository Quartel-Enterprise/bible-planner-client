plugins {
    `kotlin-dsl`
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
