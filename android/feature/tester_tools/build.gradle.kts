plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.testerTools)
    implementation(projects.core.model)
}
