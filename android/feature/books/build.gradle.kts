import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.books)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.covers)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.compose.shimmer)

    testImplementation(libs.kotlin.test.junit)
}

configurePlayStoreScreenshots()
