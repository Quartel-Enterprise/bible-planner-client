plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

// Test-only: in-memory fakes of the plan domain that every module's tests share. Depend on it from
// a test source set.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.plan.testing"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.plan)
            implementation(projects.core.model)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Date
            implementation(libs.kotlinx.datetime)
        }

        jvmMain.dependencies {
            // Core
            api(projects.core.books)
            api(projects.core.date)
            api(projects.core.provider.analytics)
            api(projects.core.provider.room)
            implementation(projects.core.books.testing)

            // Room
            api(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}
