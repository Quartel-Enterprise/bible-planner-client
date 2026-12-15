plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    api(libs.navigation3.runtime)

    // Root navigation display
    implementation(projects.core.model)
    implementation(projects.core.presentation)
    implementation(projects.core.provider.analytics)
    implementation(projects.android.designsystem)
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.compose)
    implementation(libs.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodelNavigation3)

    // Why: the scene and strategy tests, which moved here with the only copies of those scenes still drawn.
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
