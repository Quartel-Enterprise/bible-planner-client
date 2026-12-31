import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kotlinMultiplatformLibrary) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.jraska.module.graph.assertion)
    alias(libs.plugins.kover)
    // Why: puts build-logic on every build script's classpath, for :tools:agent-cli, which calls its helpers
    // (configureKotlinJvmTarget, configureCoverage) without applying one of its plugins.
    alias(libs.plugins.bibleplanner.kotlin.multiplatform) apply false
}

// version.xcconfig is the single source of truth for the app version: iOS reads it through
// `#include` in Config.xcconfig, and the lines below expose the same values to every Gradle
// module as `versionName`/`versionCode` project properties.
val appVersion: Map<String, String> = providers
    .fileContents(layout.projectDirectory.file("version.xcconfig"))
    .asText
    .get()
    .lineSequence()
    .filter { line -> '=' in line && !line.trimStart().startsWith("//") }
    .associate { line ->
        val (key, value) = line.split('=', limit = 2)
        key.trim() to value.trim()
    }

allprojects {
    appVersion.forEach { (key, value) -> extra[key] = value }
}

moduleGraphAssert {
    // Production source sets only: test-only edges (e.g. a test source set -> a :testing module) are not
    // part of the architecture. Configurations a module does not have are simply ignored.
    configurations = setOf(
        "api",
        "implementation",
        "compileOnly",
        "runtimeOnly",
        "debugImplementation",
        "releaseImplementation",
        "commonMainApi",
        "commonMainImplementation",
        "androidMainImplementation",
        "appleMainImplementation",
        "iosMainImplementation",
        "macosMainImplementation",
        "watchosMainImplementation",
        "jvmMainImplementation",
        "mobileMainImplementation",
        "webMainImplementation",
        "jsMainImplementation",
    )
    // :core:provider:koin is the composition root: it wires every feature, so it is the only core
    // module allowed to see features, and nothing below may see it.
    // Features never see each other: what two of them share lives in core, and a screen drawn inside
    // another's is put together by each native UI, not by a shared module.
    restricted = arrayOf(
        ":feature:.* -X> :feature:.*",
        ":core:(?!provider:koin ).* -X> :feature:.*",
        ":feature:.* -X> :core:provider:koin",
        ":core:(?!provider:koin ).* -X> :core:provider:koin",
        // :core:clear holds only the interfaces each domain implements for the wipe of a logout, so that implementing one
        // costs a domain no dependency. What runs them needs books, plan and sync, and only the composition root binds it.
        ":(?!core:provider:koin ).* -X> :core:clear:impl",
        // The :testing modules hold fakes for tests, so production code never depends on them.
        ":(?!\\S*:testing ).* -X> :.*:testing",
        // Native Android screens (step 2 of docs/architecture/native-ui-migration.md) sit on top of
        // the shared modules: nothing shared sees them, and they never see each other or :shared.
        ":android:feature:.* -X> :android:feature:.*",
        ":(?!(android:|androidApp )).* -X> :android:.*",
        ":android:.* -X> :shared",
        // The watch app (docs/architecture/wear-app.md) takes only what it uses from core. What it must not ship
        // through another module is caught by :wearApp:checkForbiddenDependencies, which sees the whole classpath.
        ":wearApp -X> :shared",
        ":wearApp -X> :feature:.*",
        ":wearApp -X> :core:provider:(ads|billing|koin)",
        // The same for the framework of the Apple Watch app (docs/architecture/watchos-app.md).
        ":watchShared -X> :shared",
        ":watchShared -X> :feature:.*",
        ":watchShared -X> :core:provider:(ads|billing|koin)",
    )
}

// The root merges every module that applies Kover (configureCoverage in build-logic) into one
// report, decides what counts as coverable code and sets the bar. It lives here and not in a
// convention plugin, since it configures the root project alone.
private val coverageVariant = "ci"
private val coverageMinPercent = 80

kover {
    // The variant has to exist here too, even though the root has no sources of its own
    currentProject {
        createVariant(coverageVariant) {}
    }
    reports {
        filters {
            excludes {
                // Composables are left to the Compose UI tests, which cover only the main screens
                // so far. docs/code-quality.md has the numbers for lifting this.
                annotatedBy(
                    "androidx.compose.runtime.Composable",
                    "androidx.compose.ui.tooling.preview.Preview",
                )
                // The annotation leaves behind the top-level Dp constants of the composable-only
                // packages, which no unit test can reach either. The reader keeps its screen under
                // presentation/screen, so its content and component packages are listed as well.
                packages(
                    "*.presentation.content",
                    "*.presentation.component",
                    "*.presentation.screen.content",
                    "*.presentation.screen.component",
                )
                // Koin modules are wiring, with no behaviour of their own
                packages("*.di")
                // Navigation entries: EntryProviderScope extensions that only hand a route to a
                // screen composable
                classes("*.presentation.*RootKt", "*.presentation.*NavigationKt")
                // Generated by Room, kotlinx.serialization, BuildKonfig, Compose resources, BundledFiles,
                // BundledStrings and the Compose compiler. `DefaultImpls` is the shim beside an interface
                // with a method body, for Java callers only: the body itself is measured on the interface.
                classes(
                    "*_Impl",
                    "*_Impl$*",
                    "*$\$serializer",
                    "*ComposableSingletons$*",
                    "*\$DefaultImpls",
                    "*.generated.files.*",
                    "*.generated.strings.*",
                )
                // BuildKonfig objects, each module generating its own into a `generated` package
                packages("*.generated")
                // The agent CLI's entry point: it starts the whole app against the real backend
                classes(
                    "com.quare.bibleplanner.tools.agentcli.MainKt",
                    "com.quare.bibleplanner.tools.agentcli.MainKt$*",
                    // The same for the process the Windows app starts
                    "com.quare.bibleplanner.windows.bridge.MainKt",
                    "com.quare.bibleplanner.windows.bridge.MainKt$*",
                )
            }
        }
        verify {
            rule("Line coverage of the merged report") {
                minBound(coverageMinPercent)
            }
        }
    }
}

// The merged rule is an average, so a new file with no tests barely moves it. This holds every
// file a change adds to the same bar on its own. Files the filters above exclude are not in the
// report and are skipped, and so are files with nothing to execute (interfaces, plain models) and
// the platform source sets the jvm target does not compile (androidMain, iosMain).
tasks.register("verifyNewFilesCoverage") {
    group = "verification"
    description = "Fails when a file added since coverage.baseRef (origin/main) is under the coverage bar."
    val variantSuffix = coverageVariant.replaceFirstChar { char -> char.uppercase() }
    dependsOn("koverXmlReport$variantSuffix")
    val report = layout.buildDirectory.file("reports/kover/report$variantSuffix.xml")
    val baseRef = providers.gradleProperty("coverage.baseRef").orElse("origin/main")
    // Against the working tree rather than HEAD, so a local run also sees files staged with git add
    val addedFiles = providers
        .exec { commandLine("git", "diff", "--name-only", "--diff-filter=A", baseRef.get()) }
        .standardOutput
        .asText
        .map { output -> output.lines().filter { path -> path.endsWith(".kt") } }
    val minPercent = coverageMinPercent
    val sourceRoot = Regex("/src/(?:[A-Za-z]+Main|main)/kotlin/")
    doLast {
        val factory = DocumentBuilderFactory.newInstance()
        // The report names a DTD that is not on disk, and the parser would otherwise try to load it
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        val sourceFiles = factory.newDocumentBuilder().parse(report.get().asFile).getElementsByTagName("sourcefile")
        // "<package path>/<File>.kt" to (covered, total) lines
        val linesBySource = (0 until sourceFiles.length)
            .map { index -> sourceFiles.item(index) as Element }
            .groupBy { sourceFile ->
                "${(sourceFile.parentNode as Element).getAttribute("name")}/${sourceFile.getAttribute("name")}"
            }.mapValues { (_, sameSource) ->
                val counters = sameSource.mapNotNull { sourceFile ->
                    val children = sourceFile.childNodes
                    (0 until children.length)
                        .map { index -> children.item(index) }
                        .filterIsInstance<Element>()
                        .firstOrNull { child -> child.tagName == "counter" && child.getAttribute("type") == "LINE" }
                }
                val covered = counters.sumOf { counter -> counter.getAttribute("covered").toInt() }
                covered to covered + counters.sumOf { counter -> counter.getAttribute("missed").toInt() }
            }.filterValues { lines -> lines.second > 0 }
        val measured = addedFiles.get().mapNotNull { path ->
            val source = sourceRoot.split(path, limit = 2).getOrNull(1) ?: return@mapNotNull null
            linesBySource[source]?.let { lines -> path to lines }
        }
        val belowTheBar = measured.filter { (_, lines) -> lines.first * 100 < minPercent * lines.second }
        logger.lifecycle(
            "verifyNewFilesCoverage: ${measured.size} new measured file(s), ${belowTheBar.size} below $minPercent%",
        )
        if (belowTheBar.isNotEmpty()) {
            val details = belowTheBar.joinToString(separator = "\n") { (path, lines) ->
                "  ${lines.first * 100 / lines.second}% (${lines.first}/${lines.second} lines)  $path"
            }
            throw GradleException("New files must have at least $minPercent% line coverage:\n$details")
        }
    }
}

// Why: supabase-kt doesn't publish watchosDeviceArm64, the slice App Store Connect asks for, so the watch compiles against a
// fork with the same sources plus that target. The other platforms keep the official library. The fork replaces whatever
// version is asked for, at the catalog's version: a bump the fork hasn't followed fails to resolve for the watch.
private val supabaseForkVersion = "${libs.versions.supabase.get()}-watchos64"
private val supabaseForkModules =
    listOf("supabase-kt", "auth-kt", "functions-kt", "postgrest-kt", "realtime-kt", "storage-kt")

subprojects {
    val modulePath = path
    configurations.matching { it.name.contains("watchos", ignoreCase = true) }.configureEach {
        resolutionStrategy.dependencySubstitution {
            supabaseForkModules.forEach { name ->
                substitute(module("io.github.jan-tennert.supabase:$name"))
                    .using(module("software.quare.supabase:$name:$supabaseForkVersion"))
            }
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlinx.kover") {
        rootProject.dependencies.add("kover", rootProject.dependencies.project(modulePath))
    }

    // Configure Kotlin compiler to use -Xexpect-actual-classes flag
    // This suppresses warnings about expect/actual classes being in Beta
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }

    /*
     * Why: a target compiles a shared source set (commonMain, appleMain, watchosMain) with its own libraries, so code that
     * only holds for each target on its own passes every target's compilation: an NSUInteger, 32 bits on one watch slice
     * and 64 on the other Apple targets, or a function a library declares per platform and not in common code. Compiling
     * the source set as the one its targets share is what tells them apart, and only `assemble` did it.
     * allMetadataJar is no substitute: it compiles a module's commonMain alone. A module's task also compiles the shared
     * source sets of the modules it depends on, which its own are compiled against (docs/code-quality.md).
     */
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        val metadataCompilations = extensions.getByType<KotlinMultiplatformExtension>().metadata().compilations
        tasks.register("compileSharedSourceSets") {
            group = "verification"
            description = "Compiles every source set several targets share as that shared source set."
            dependsOn(provider { metadataCompilations.map { compilation -> compilation.compileTaskProvider } })
        }
    }
}

// The native screens whose unit tests draw Google Play's bare captures (see configurePlayStoreScreenshots in build-logic).
private val nativePlayScreenshotModules = listOf(
    ":android:feature:books",
    ":android:feature:reading_plan",
    ":android:feature:day",
    ":android:feature:chat",
    ":android:feature:day_study",
    ":android:feature:read",
    ":android:feature:episodes",
)

tasks.register("capturePlayArt") {
    group = "store-screenshots"
    description = "Draws Google Play's bare captures under Robolectric. Needs -PplayArt."
    dependsOn(nativePlayScreenshotModules.map { modulePath -> "$modulePath:testDebugUnitTest" })
}

// Why: without -PplayArt the test tasks may be up to date or come from the cache, so capturePlayArt would pass having
// drawn nothing (the captures are no declared output). Asked for alone, it fails before anything runs.
if (
    gradle.startParameter.taskNames.any { requested -> requested.substringAfterLast(':') == "capturePlayArt" } &&
    !providers.gradleProperty("playArt").isPresent
) {
    throw GradleException(
        "capturePlayArt draws the Play captures only with -PplayArt: ./gradlew capturePlayArt -PplayArt",
    )
}

// The unit tests of every native Android module, which the build job of CI runs next to the app's.
tasks.register("nativeAndroidUnitTests") {
    group = "verification"
    description = "Runs the unit tests of every android/* module, including the native Play screenshot generators."
    dependsOn(
        subprojects
            .filter { module -> module.path.startsWith(":android:") && module.subprojects.isEmpty() }
            .map { module -> "${module.path}:testDebugUnitTest" },
    )
}
