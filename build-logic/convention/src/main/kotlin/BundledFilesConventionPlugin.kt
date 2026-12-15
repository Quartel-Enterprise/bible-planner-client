import com.bibleplanner.buildlogic.GenerateBundledFilesTask
import com.bibleplanner.buildlogic.addGeneratedCommonSource
import com.bibleplanner.buildlogic.buildGeneratedPackageName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register

/*
 * Why: generates `BundledFiles`, which reads the files under src/commonMain/bundledFiles on every target, in place of
 * Compose resources' Res.readBytes, in the bibleplanner.<module path>.generated.files package. See
 * docs/architecture/data-sources.md.
 */
class BundledFilesConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val sourceDirectory = layout.projectDirectory.dir(SOURCE_DIRECTORY)
            val generate = tasks.register<GenerateBundledFilesTask>("generateBundledFiles") {
                if (sourceDirectory.asFile.isDirectory) this.sourceDirectory.set(sourceDirectory)
                packageName.set(buildGeneratedPackageName(kind = "files"))
                outputDirectory.set(layout.buildDirectory.dir(OUTPUT_DIRECTORY))
            }
            addGeneratedCommonSource(task = generate) { task -> task.outputDirectory }
        }
    }

    private companion object {
        const val SOURCE_DIRECTORY = "src/commonMain/bundledFiles"
        const val OUTPUT_DIRECTORY = "generated/bundledFiles/commonMain/kotlin"
    }
}
