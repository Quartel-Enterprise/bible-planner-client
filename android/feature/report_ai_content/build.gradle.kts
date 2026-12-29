plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.reportAiContent)
    implementation(projects.core.model)
    implementation(libs.androidx.lifecycle.runtimeCompose)
}
