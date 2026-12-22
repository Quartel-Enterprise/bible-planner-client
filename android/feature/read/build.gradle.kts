import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.android.noteDrawing)
    implementation(libs.compose.shimmer)
    // Why: the day reading complete banner formats the planned day.
    implementation(projects.core.utils)
    implementation(libs.kotlinx.datetime)
    implementation(projects.feature.read)
    implementation(projects.feature.dayReadingComplete)
    implementation(projects.feature.verse.addNote)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.chapterListening)
    implementation(projects.core.chapterStudy)
    implementation(projects.core.verseAnnotations)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.quare.loadable)
    testImplementation(libs.kotlin.test.junit)
}

configurePlayStoreScreenshots()
