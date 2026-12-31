plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.bookDetails)
    implementation(projects.feature.episodes)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.episodes)
    implementation(libs.compose.shimmer)

    testImplementation(libs.kotlin.test.junit)
}
