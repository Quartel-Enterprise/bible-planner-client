package com.bibleplanner.buildlogic

import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

/**
 * Whether the build includes `watchosDeviceArm64`, the 64-bit slice App Store Connect asks for. Off unless
 * `-PwatchosDeviceArm64` is passed: supabase-kt doesn't publish it yet, nor do the versions of
 * `software.quare:connectivity` and `software.quare:loadable` pinned today (they do from 1.4.0 and 1.3.0), so a module
 * that uses them can't resolve its dependencies for it. See
 * docs/architecture/watchos-app.md.
 */
val Project.includesWatchosDeviceArm64: Boolean
    get() = providers
        .gradleProperty("watchosDeviceArm64")
        // Why: the bare flag has an empty value.
        .map { value -> value.isEmpty() || value.toBoolean() }
        .getOrElse(false)

/** `watchosArm64` is the arm64_32 slice, of the watches before Series 9. */
fun KotlinMultiplatformExtension.addWatchosTargets(project: Project): List<KotlinNativeTarget> = listOfNotNull(
    watchosArm64(),
    watchosSimulatorArm64(),
    if (project.includesWatchosDeviceArm64) watchosDeviceArm64() else null,
)
