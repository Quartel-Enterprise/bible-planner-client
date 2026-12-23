import com.bibleplanner.buildlogic.addWatchosTargets
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Adds the Apple Watch targets to a core module the watch app uses, on top of `bibleplanner.kotlin.multiplatform`.
 * Opt-in, module by module: the ones no watch screen reaches keep building for the phone, the Mac and the web alone.
 */
class WatchosConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(KotlinMultiplatformConventionPlugin::class.java)
            extensions.configure<KotlinMultiplatformExtension> {
                addWatchosTargets(project)
            }
        }
    }
}
