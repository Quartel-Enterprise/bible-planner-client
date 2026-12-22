plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.android.noteDrawing)
    implementation(projects.feature.verse.addNote)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(libs.androidx.compose.materialIconsExtended)
}
