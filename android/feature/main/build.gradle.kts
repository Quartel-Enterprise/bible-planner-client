plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.main)
    implementation(projects.core.model)
    implementation(projects.core.profile)
    implementation(projects.core.provider.analytics)
    implementation(libs.androidx.compose.materialIconsExtended)

    // Why: NavTabState, the tabs' back stacks this screen keeps, moved here from the shared module with its tests.
    implementation(libs.navigation3.runtime)
    testImplementation(libs.kotlin.test.junit)
}
