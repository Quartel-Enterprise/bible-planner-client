package com.bibleplanner.buildlogic

import org.gradle.api.NamedDomainObjectProvider
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.KotlinDependencyHandler
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import java.io.File

private const val STORE_SCREENSHOTS_GRADLE_PROPERTY = "bibleplanner.storeScreenshots"
private const val TWIN_SUFFIX = "Off"

/*
 * Why: the sample data of the store captures, the store video and the README's image is compiled only into the builds
 * that draw them, which pass -Pbibleplanner.storeScreenshots=true. Every other build, a release's included, gets the
 * module's twin, which does nothing or refuses. See docs/store-listing-screenshots.md, which names those builds.
 */
private val Project.includesStoreScreenshotsSeed: Boolean
    get() = providers.gradleProperty(STORE_SCREENSHOTS_GRADLE_PROPERTY).orNull == "true"

/**
 * Compiles the store captures' seed into [sourceSet] with the flag, and the module's twin without it.
 *
 * [ownFolder] names the module's own folder of the seed under `src`, its entry point on that platform; the twin is the
 * folder of the same name ending in `Off`. [parts] are the folders of the seed other modules compile too, each with the
 * dependencies its files need. [ownDependencies] adds what only the module's own folder needs, with the flag alone.
 */
fun Project.configureStoreScreenshotsSeed(
    sourceSet: NamedDomainObjectProvider<KotlinSourceSet>,
    ownFolder: String,
    parts: List<StoreScreenshotsSeedPart>,
    ownDependencies: KotlinDependencyHandler.() -> Unit = {},
) {
    val includesSeed = includesStoreScreenshotsSeed
    sourceSet.configure {
        if (includesSeed) {
            kotlin.srcDir("src/$ownFolder/kotlin")
            addSeedParts(
                sourceSet = this,
                parts = parts,
            )
            dependencies(ownDependencies)
        } else {
            kotlin.srcDir("src/$ownFolder$TWIN_SUFFIX/kotlin")
        }
    }
}

/**
 * Where [part]'s files are, for a module that compiles them without the flag and with its own dependencies, as
 * :wearApp's unit tests do.
 */
fun Project.getStoreScreenshotsSeedFolder(part: StoreScreenshotsSeedPart): File = rootProject.file(part.folder)

private fun Project.addSeedParts(
    sourceSet: KotlinSourceSet,
    parts: List<StoreScreenshotsSeedPart>,
) {
    parts.forEach { part -> sourceSet.kotlin.srcDir(getStoreScreenshotsSeedFolder(part)) }
    val catalog = libs
    // Why: two parts may need the same library or module, which the source set then names once.
    val platforms = parts.flatMap { part -> part.platforms }.distinct()
    val libraries = parts.flatMap { part -> part.libraries }.distinct()
    val modules = parts.flatMap { part -> part.modules }.distinct()
    sourceSet.dependencies {
        platforms.forEach { alias -> implementation(project.dependencies.platform(catalog.findSeedLibrary(alias))) }
        libraries.forEach { alias -> implementation(catalog.findSeedLibrary(alias)) }
        modules.forEach { path -> implementation(project(path)) }
    }
}

// Why: an alias is a plain string here, so a renamed catalog entry would otherwise fail as "No value present".
private fun VersionCatalog.findSeedLibrary(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).orElseThrow {
        IllegalStateException("StoreScreenshotsSeedPart names $alias, which gradle/libs.versions.toml lacks")
    }
