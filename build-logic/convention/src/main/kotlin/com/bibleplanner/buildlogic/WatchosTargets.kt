package com.bibleplanner.buildlogic

import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

/**
 * `watchosArm64` is the arm64_32 slice, of the watches before Series 9, and `watchosDeviceArm64` the 64-bit one App Store
 * Connect asks for.
 */
fun KotlinMultiplatformExtension.addWatchosTargets(): List<KotlinNativeTarget> = listOf(
    watchosArm64(),
    watchosDeviceArm64(),
    watchosSimulatorArm64(),
)
