import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.episodes)
    implementation(projects.core.model)
    implementation(projects.core.books)
    // Why: the player draws the timeline's frames and offers the listening player's sleep timer options.
    implementation(projects.core.episodes)
    implementation(projects.core.chapterListening)
    // Why: the player lists its keys in the system's keyboard shortcuts helper.
    implementation(projects.core.provider.platform)
    implementation(projects.core.utils)
    implementation(libs.compose.shimmer)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.coil.compose)

    testImplementation(libs.kotlin.test.junit)
}

configurePlayStoreScreenshots()
