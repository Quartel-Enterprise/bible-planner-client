plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.editProfile)
    implementation(projects.core.model)
    implementation(projects.core.profile)
    implementation(projects.core.image)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.filekit.dialogs.compose)
    implementation(libs.coil.compose)
}
