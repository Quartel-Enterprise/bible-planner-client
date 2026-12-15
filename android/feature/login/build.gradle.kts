plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.login)
    implementation(projects.core.model)

    // Why: the native Google and Apple sign-in (NativeSignInLauncher).
    implementation(project.dependencies.platform(libs.supabase.bom))
    implementation(libs.supabase.compose.auth)
}
