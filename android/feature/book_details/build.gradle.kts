import com.bibleplanner.buildlogic.configureRobolectricTests

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

android {
    // Why: the tests of a composable start Compose's empty activity, found in the merged manifest.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.feature.bookDetails)
    implementation(projects.feature.episodes)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.episodes)
    implementation(libs.compose.shimmer)

    testImplementation(libs.androidx.compose.ui.testJunit4Android)
    testImplementation(libs.androidx.compose.ui.testManifest)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.robolectric)
}

configureRobolectricTests()
