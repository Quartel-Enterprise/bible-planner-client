import com.bibleplanner.buildlogic.GenerateBundledStringsTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/*
 * Why: generates `BundledStrings`, the module's strings.xml texts as Kotlin, which the shared code reads in the app's
 * language on every target in place of Compose resources' getString. Its package follows the module's path, as the
 * Compose `Res` one does: :core:books gets bibleplanner.core.books.generated.strings. See
 * docs/architecture/data-sources.md.
 */
class BundledStringsConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val sourceDirectory = layout.projectDirectory.dir(SOURCE_DIRECTORY)
            val generatedPackage =
                "bibleplanner.${path.removePrefix(":").replace(':', '.').replace('-', '_')}.generated.strings"
            val generate = tasks.register<GenerateBundledStringsTask>("generateBundledStrings") {
                if (sourceDirectory.asFile.isDirectory) this.sourceDirectory.set(sourceDirectory)
                packageName.set(generatedPackage)
                outputDirectory.set(layout.buildDirectory.dir(OUTPUT_DIRECTORY))
            }
            // Why: the IDE sync resolves BundledStrings too, as it does Compose's Res, without a build first.
            tasks.matching { task -> task.name == "prepareKotlinIdeaImport" }.configureEach { dependsOn(generate) }
            pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
                extensions.configure<KotlinMultiplatformExtension> {
                    sourceSets.getByName("commonMain").kotlin.srcDir(generate.flatMap { task -> task.outputDirectory })
                }
            }
        }
    }

    private companion object {
        const val SOURCE_DIRECTORY = "src/commonMain/composeResources"
        const val OUTPUT_DIRECTORY = "generated/bundledStrings/commonMain/kotlin"
    }
}
