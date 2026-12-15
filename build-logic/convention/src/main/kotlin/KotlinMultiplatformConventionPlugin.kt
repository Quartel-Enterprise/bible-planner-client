import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import com.bibleplanner.buildlogic.configureCoverage
import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.bibleplanner.buildlogic.getAndroidSdkVersions
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KotlinMultiplatformConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("org.jetbrains.kotlin.multiplatform")
                apply("com.android.kotlin.multiplatform.library")
            }

            val sdkVersions = getAndroidSdkVersions()

            // Configure Kotlin Multiplatform extension
            extensions.configure<KotlinMultiplatformExtension> {
                (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryExtension>(
                    "androidLibrary",
                ) {
                    compileSdk {
                        version = release(sdkVersions.compileSdk) { minorApiLevel = sdkVersions.compileSdkMinor }
                    }
                    minSdk = sdkVersions.minSdk
                    experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
                }

                // Configure iOS targets
                listOf(
                    iosArm64(), // for ios devices
                    iosSimulatorArm64(), // for ios simulators in Apple silicon Mac computer
                ).forEach { iosTarget ->
                    iosTarget.binaries.framework {
                        baseName = path.substring(1).replace(':', '-')
                    }
                }

                // Why: the native macOS app shares the iOS app's SwiftUI screens over the same Kotlin modules. Apple
                // silicon only: several of the libraries the modules use publish no macosX64 variant.
                macosArm64()

                // Why: the React web app reaches the ViewModels through the js target, not Kotlin/Wasm, which
                // can't export generic classes, fun interfaces or lambdas.
                js {
                    browser()
                    // Why: ES modules keep import.meta.url, which the Room worker URL and Vite's bundling need.
                    useEsModules()
                }

                // remove expect actual warning
                compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")
            }

            configureKotlinJvmTarget()
            configureCoverage()

            // Why: a JVM test that draws with AWT (the avatar cropper's BufferedImage) would otherwise run as a macOS app,
            // with a Dock icon that takes the keyboard focus; headless AWT never registers with the window server.
            tasks.withType<Test>().configureEach {
                systemProperty("java.awt.headless", true)
            }

            pluginManager.withPlugin("com.codingfeline.buildkonfig") {
                tasks.matching { it.name.contains("ArtProfile") }.configureEach {
                    dependsOn("generateBuildKonfig")
                }
            }
        }
    }
}
