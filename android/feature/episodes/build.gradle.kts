plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.episodes)
    implementation(projects.core.model)
    implementation(projects.core.books)
    // Why: the player draws the timeline's frames and offers the listening player's sleep timer options.
    implementation(projects.core.episodes)
    implementation(projects.core.chapterListening)
    implementation(projects.core.utils)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.coil.compose)
    // Book names and group titles stay in the shared Compose resources instead of being duplicated.
    implementation(libs.compose.components.resources)
}
