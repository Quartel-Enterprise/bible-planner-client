plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

// Test-only: what the Play Store screenshot generators of the native screens share, their devices,
// cases and capture, added to a module's unit tests by build-logic's PlayStoreScreenshots. It renders
// under Robolectric and captures with Compose's ui-test, so it exposes both.
dependencies {
    api(libs.androidx.compose.ui.testJunit4Android)
    api(libs.robolectric)
    // Why: the episodes' and the watch's captures read their pictures through the app's own image loader.
    implementation(libs.coil.compose)
}
