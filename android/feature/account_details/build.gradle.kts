plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.accountDetails)
    implementation(projects.core.model)
    implementation(projects.core.date)
    implementation(projects.core.devices)
    implementation(projects.core.profile)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.kotlinx.datetime)
}
