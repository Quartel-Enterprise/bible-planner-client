plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.bookFinale)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.covers)
}
