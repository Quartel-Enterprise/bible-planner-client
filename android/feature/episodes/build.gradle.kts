plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.episodes)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(libs.androidx.compose.materialIconsExtended)
    // Book names and group titles stay in the shared Compose resources instead of being duplicated.
    implementation(libs.compose.components.resources)
}
