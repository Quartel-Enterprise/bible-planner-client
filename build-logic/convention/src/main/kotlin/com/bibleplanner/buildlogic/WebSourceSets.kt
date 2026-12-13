package com.bibleplanner.buildlogic

import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/*
 * Why: a module that adds its own dependsOn edges turns off the default hierarchy, so webMain no longer
 * feeds the js target; this puts that edge back. Only such a module calls it: an edge added by hand in
 * every module would turn the default hierarchy off everywhere.
 */
fun KotlinMultiplatformExtension.dependJsMainOnWebMain() {
    val webMain = sourceSets.findByName("webMain") ?: return
    val jsMain = sourceSets.findByName("jsMain") ?: return
    if (webMain !in jsMain.dependsOn) {
        jsMain.dependsOn(webMain)
    }
}
