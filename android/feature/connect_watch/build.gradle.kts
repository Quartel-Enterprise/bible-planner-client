plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.connectWatch)
    implementation(projects.core.model)
}
