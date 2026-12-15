plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

// Test-only: what the Play Store screenshot generators of the native screens share, their devices,
// cases and capture, added to a module's unit tests by build-logic's PlayStoreScreenshots. It renders
// under Robolectric with Roborazzi, so it exposes them.
dependencies {
    api(libs.androidx.compose.ui.testJunit4Android)
    api(libs.robolectric)
    api(libs.roborazzi)
    api(libs.roborazzi.compose)
    api(libs.roborazzi.accessibility.check)
}
