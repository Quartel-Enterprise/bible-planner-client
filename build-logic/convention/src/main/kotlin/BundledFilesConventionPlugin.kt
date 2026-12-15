import com.bibleplanner.buildlogic.GenerateBundledFilesTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/*
 * Why: generates `BundledFiles`, which reads the files under src/commonMain/bundledFiles on every target, in place of
 * Compose resources' Res.readBytes. Its package follows the module's path, as the Compose `Res` one does:
 * :core:books gets bibleplanner.core.books.generated.files. See docs/architecture/data-sources.md.
 */
class BundledFilesConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val sourceDirectory = layout.projectDirectory.dir(SOURCE_DIRECTORY)
            val generatedPackage =
                "bibleplanner.${path.removePrefix(":").replace(':', '.').replace('-', '_')}.generated.files"
            val generate = tasks.register<GenerateBundledFilesTask>("generateBundledFiles") {
                if (sourceDirectory.asFile.isDirectory) this.sourceDirectory.set(sourceDirectory)
                packageName.set(generatedPackage)
                outputDirectory.set(layout.buildDirectory.dir(OUTPUT_DIRECTORY))
            }
            // Why: the IDE sync resolves BundledFiles too, as it does Compose's Res, without a build first.
            tasks.matching { task -> task.name == "prepareKotlinIdeaImport" }.configureEach { dependsOn(generate) }
            pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
                extensions.configure<KotlinMultiplatformExtension> {
                    sourceSets.getByName("commonMain").kotlin.srcDir(generate.flatMap { task -> task.outputDirectory })
                }
            }
        }
    }

    private companion object {
        const val SOURCE_DIRECTORY = "src/commonMain/bundledFiles"
        const val OUTPUT_DIRECTORY = "generated/bundledFiles/commonMain/kotlin"
    }
}
