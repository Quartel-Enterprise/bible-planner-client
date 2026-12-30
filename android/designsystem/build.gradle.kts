import com.bibleplanner.buildlogic.configureRobolectricTests

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

android {
    // Why: the tests that draw a dialog or a list start Compose's empty activity, found in the merged manifest.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    // Why: AppTheme takes the app's Theme and ContrastType, and the font families map its ReaderFont and ShareCardFont.
    api(projects.core.model)
    implementation(projects.core.utils)
    implementation(projects.core.books)
    // Why: the sort button lists the name orders every searchable list shares.
    implementation(projects.core.search)
    // Why: the photo screens draw the encoded photos their ViewModels hold.
    api(projects.core.image)
    implementation(projects.core.presentation)
    implementation(libs.androidx.compose.materialIconsExtended)
    // Why: the Episodes tab, a series and a book name the episode to go on with by the kind the shared code picked.
    implementation(projects.core.episodes)
    implementation(projects.core.date)
    implementation(projects.core.verseAnnotations)
    implementation(libs.coil.compose)
    implementation(libs.compose.shimmer)
    implementation(libs.kotlinx.datetime)
    // Why: the screens read the hinge of a foldable to keep panes off it.
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.window)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.androidx.compose.ui.testJunit4Android)
    testImplementation(libs.androidx.compose.ui.testManifest)
    testImplementation(libs.robolectric)
}

configureRobolectricTests()
