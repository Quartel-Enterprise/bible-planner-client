package com.bibleplanner.buildlogic

import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

// Why: a generated class's package follows the module's path, as Compose's `Res` one does: :core:books gets
// bibleplanner.core.books.generated.<kind>.
internal fun Project.buildGeneratedPackageName(kind: String): String =
    "bibleplanner.${path.removePrefix(":").replace(':', '.').replace('-', '_')}.generated.$kind"

// Why: the generated source compiles with commonMain, and the IDE sync generates it too, as it does Compose's Res,
// so the code that uses it resolves without a build first.
internal fun <T : Task> Project.addGeneratedCommonSource(
    task: TaskProvider<T>,
    outputDirectory: (T) -> Provider<Directory>,
) {
    tasks.matching { candidate -> candidate.name == "prepareKotlinIdeaImport" }.configureEach { dependsOn(task) }
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").kotlin.srcDir(task.flatMap(outputDirectory))
        }
    }
}
