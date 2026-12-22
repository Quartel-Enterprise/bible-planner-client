plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    // Why: the canvas takes and gives back the shared drawing, so whoever shows it sees its types.
    api(projects.core.verseAnnotations)
    implementation(projects.android.designsystem)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.ink.authoring.compose)
    implementation(libs.androidx.ink.brush)
    implementation(libs.androidx.ink.brush.compose)
    implementation(libs.androidx.ink.geometry)
    implementation(libs.androidx.ink.rendering)
    implementation(libs.androidx.ink.strokes)

    testImplementation(libs.kotlin.test.junit)
}
