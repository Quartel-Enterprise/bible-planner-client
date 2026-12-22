plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.legal)
    implementation(projects.core.legal)
    implementation(projects.core.model)

    implementation(libs.compose.shimmer)
    implementation(libs.androidx.compose.materialIconsExtended)
}
