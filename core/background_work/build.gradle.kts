plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.backgroundwork"
    }

    jvm()
}
