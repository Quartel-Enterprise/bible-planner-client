package com.bibleplanner.buildlogic

import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

/*
 * Why: a module that adds its own dependsOn edges turns off the default hierarchy, so the watch targets no longer
 * share watchosMain nor see the module's Apple code; this puts those edges back. Only such a module calls it.
 */
fun KotlinMultiplatformExtension.dependWatchosMainOn(vararg parents: KotlinSourceSet) {
    val watchosMain = sourceSets.maybeCreate("watchosMain")
    parents.forEach(watchosMain::dependsOn)
    listOf(
        "watchosArm64Main",
        "watchosDeviceArm64Main",
        "watchosSimulatorArm64Main",
    ).mapNotNull(sourceSets::findByName).forEach { it.dependsOn(watchosMain) }
}
