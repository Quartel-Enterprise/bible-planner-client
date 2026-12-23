package com.bibleplanner.buildlogic

import org.gradle.api.Project
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.withType
import java.time.Duration

private const val TEST_HEAP = "2g"
private const val RENDER_TIMEOUT_MINUTES = 15L
private const val RENDER_SLOT_SERVICE = "robolectricRenderSlot"

// Why: each module that draws screens forks a Robolectric JVM. Several at once, next to the Gradle and Kotlin daemons
// and R8 in CI's build job, ran the 16 GB runner out of memory, so they take turns.
internal abstract class RobolectricRenderSlot : BuildService<BuildServiceParameters.None>

/**
 * Sets up the unit tests of a module that draws its screens under Robolectric. One module's screens fit in a 2 GB heap,
 * since CI's build job shares its 16 GB runner with the Gradle (8 GB) and Kotlin (4 GB) daemons, and a render that never
 * goes idle fails after the timeout instead of running until the runner dies.
 */
fun Project.configureRobolectricTests() {
    val renderSlot = gradle.sharedServices.registerIfAbsent(
        RENDER_SLOT_SERVICE,
        RobolectricRenderSlot::class.java,
    ) {
        maxParallelUsages.set(1)
    }
    tasks.withType<Test>().configureEach {
        usesService(renderSlot)
        maxHeapSize = TEST_HEAP
        timeout.set(Duration.ofMinutes(RENDER_TIMEOUT_MINUTES))
    }
}
