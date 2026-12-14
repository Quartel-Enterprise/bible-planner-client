import com.android.build.api.dsl.LibraryExtension
import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.bibleplanner.buildlogic.getAndroidSdkVersions
import com.bibleplanner.buildlogic.javaVersion
import com.bibleplanner.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/*
 * Why: the native Android UI lives in :android:* library modules (Blitz Split's layout), apart from the
 * shared feature modules that iOS still draws with Compose Multiplatform until step 4.
 */
class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.library")
                apply(
                    libs
                        .findPlugin("compose-compiler")
                        .get()
                        .get()
                        .pluginId,
                )
            }

            val sdkVersions = getAndroidSdkVersions()
            extensions.configure<LibraryExtension> {
                namespace = createNamespace()
                compileSdk {
                    version = release(sdkVersions.compileSdk) { minorApiLevel = sdkVersions.compileSdkMinor }
                }
                defaultConfig {
                    minSdk = sdkVersions.minSdk
                }
                // Why: the same JVM target as the shared modules, so their inline functions inline here.
                compileOptions {
                    sourceCompatibility = javaVersion
                    targetCompatibility = javaVersion
                }
            }
            configureKotlinJvmTarget()

            dependencies {
                // Why: native Android code takes Compose from androidx directly, not through Compose Multiplatform.
                add("implementation", platform(libs.findLibrary("androidx-compose-bom").get()))
                listOf(
                    "androidx-compose-runtime",
                    "androidx-compose-foundation",
                    "androidx-compose-material3",
                    "androidx-compose-ui-core",
                    "androidx-compose-ui-toolingPreview",
                    "androidx-compose-materialIconsCore",
                ).forEach { alias -> add("implementation", libs.findLibrary(alias).get()) }
                add("debugImplementation", libs.findLibrary("androidx-compose-ui-tooling").get())
                // Why: a feature screen builds its Navigation 3 entry with the shared ViewModel from Koin.
                if (path.startsWith(FEATURE_PATH_PREFIX)) {
                    checkNativeEntryFactoryIsListed()
                    add("implementation", platform(libs.findLibrary("koin-bom").get()))
                    add("implementation", libs.findLibrary("koin-compose-viewmodel").get())
                    add("implementation", libs.findLibrary("navigation3-ui").get())
                    add("implementation", project(DESIGN_SYSTEM_PATH))
                    add("implementation", project(NAVIGATION_PATH))
                }
            }
        }
    }

    // Why: the app finds native screens with ServiceLoader, so an unlisted factory would silently keep the shared UI.
    private fun Project.checkNativeEntryFactoryIsListed() {
        val servicesFile = file("src/main/resources/META-INF/services/$NATIVE_ENTRY_FACTORY")
        val servicesPath = servicesFile.relativeTo(rootDir)
        check(servicesFile.isFile) {
            "$path must list its NativeEntryFactory implementation in $servicesPath"
        }
        // Why: a services file copied from another screen's module would point at that screen's factory instead.
        val namespace = createNamespace()
        val listedFactories = servicesFile
            .readLines()
            .map { line -> line.substringBefore('#').trim() }
            .filter { line -> line.isNotEmpty() }
        check(listedFactories.isNotEmpty() && listedFactories.all { factory -> factory.startsWith("$namespace.") }) {
            "$servicesPath must list this module's own NativeEntryFactory implementation, under package $namespace"
        }
    }

    // Why: :android:feature:delete_notes becomes com.quare.bibleplanner.android.feature.deletenotes, the package.
    private fun Project.createNamespace(): String = "com.quare.bibleplanner" +
        path
            .replace(
                oldChar = ':',
                newChar = '.',
            ).replace(
                oldValue = "_",
                newValue = "",
            )

    private companion object {
        const val DESIGN_SYSTEM_PATH = ":android:designsystem"
        const val NAVIGATION_PATH = ":android:navigation"
        const val NATIVE_ENTRY_FACTORY = "com.quare.bibleplanner.android.navigation.NativeEntryFactory"
        const val FEATURE_PATH_PREFIX = ":android:feature:"
    }
}
