import com.bibleplanner.buildlogic.GenerateBundledStringsTask
import com.bibleplanner.buildlogic.addGeneratedCommonSource
import com.bibleplanner.buildlogic.buildGeneratedPackageName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register

/*
 * Why: generates `BundledStrings`, the module's strings.xml texts as Kotlin, which the shared code reads in the app's
 * language on every target in place of Compose resources' getString, in the
 * bibleplanner.<module path>.generated.strings package. See docs/architecture/data-sources.md.
 */
class BundledStringsConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val sourceDirectory = layout.projectDirectory.dir(SOURCE_DIRECTORY)
            val generate = tasks.register<GenerateBundledStringsTask>("generateBundledStrings") {
                // Why: only the values files are an input, so a changed image or font regenerates nothing.
                sourceFiles.from(fileTree(sourceDirectory) { include(VALUES_FILES) })
                packageName.set(buildGeneratedPackageName(kind = "strings"))
                outputDirectory.set(layout.buildDirectory.dir(OUTPUT_DIRECTORY))
            }
            addGeneratedCommonSource(task = generate) { task -> task.outputDirectory }
            // Why: the generated code is made of :core:utils's BundledString, so a module needn't add it by hand.
            if (path != CORE_UTILS) {
                pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
                    dependencies.add("commonMainImplementation", project(CORE_UTILS))
                }
            }
        }
    }

    private companion object {
        const val SOURCE_DIRECTORY = "src/commonMain/composeResources"
        const val VALUES_FILES = "values*/*.xml"
        const val OUTPUT_DIRECTORY = "generated/bundledStrings/commonMain/kotlin"
        const val CORE_UTILS = ":core:utils"
    }
}
