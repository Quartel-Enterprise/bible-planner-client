plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.connectionTrouble)
    implementation(projects.core.connection)
    implementation(projects.core.model)
}
