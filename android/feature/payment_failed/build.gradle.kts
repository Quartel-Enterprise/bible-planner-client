plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.paymentFailed)
    implementation(projects.core.model)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.kotlinx.datetime)
}
