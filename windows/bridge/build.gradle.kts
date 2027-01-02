import com.bibleplanner.buildlogic.StoreScreenshotsSeedPart
import com.bibleplanner.buildlogic.configureCoverage
import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.bibleplanner.buildlogic.configureStoreScreenshotsSeed
import com.bibleplanner.buildlogic.loadAppCheckDebugToken
import com.bibleplanner.buildlogic.loadDevSignInSecret
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

// The process the Windows app runs the shared Kotlin in. See docs/architecture/windows-app.md.
configureKotlinJvmTarget()

configureCoverage()

/*
 * Why: the sample reading of the README's image and the Microsoft Store's captures, compiled only for them
 * (scripts/readme-hero/capture-windows.ps1, scripts/store-screenshots/capture-windows.ps1). The seed is the other apps'
 * own files, so every image shows one reading.
 */
configureStoreScreenshotsSeed(
    sourceSet = kotlin.sourceSets.main,
    ownFolder = "storeScreenshots",
    parts = listOf(
        StoreScreenshotsSeedPart.SAMPLE,
        StoreScreenshotsSeedPart.READING,
    ),
)

// Why: Windows' own player plays the audio, so the MP3 decoder of the JVM's, an LGPL library, never ships with the app.
configurations.runtimeClasspath {
    exclude(
        group = "javazoom",
        module = "jlayer",
    )
}

// Why: the app draws the screens, so nothing here paints with Skia, whose libraries for every system are some 45 MB.
configurations.runtimeClasspath {
    exclude(
        group = "org.jetbrains.skiko",
        module = "skiko-awt-runtime-all",
    )
}

// Why: the library would copy its DLL to the temporary folder on every start and leave it there, since Windows deletes no
// file in use, and can't load it from a folder whose name has letters Java doesn't take. The app says where this one is.
val sqliteLibrary = configurations.runtimeClasspath.map { classpath ->
    classpath
        .filter { jar -> jar.name.startsWith("sqlite-bundled-jvm") }
        .map(::zipTree)
}

dependencies {
    implementation(projects.shared)
    implementation(projects.core.books)
    implementation(projects.core.chapterListening)
    implementation(projects.core.chapterStudy)
    implementation(projects.core.connection)
    implementation(projects.core.covers)
    implementation(projects.core.date)
    implementation(projects.core.dayStudy)
    implementation(projects.core.devSignIn)
    implementation(projects.core.image)
    implementation(projects.core.legal)
    implementation(projects.core.proStatus)
    implementation(projects.core.profile)
    implementation(projects.core.provider.appCheck)
    implementation(projects.core.provider.billing)
    implementation(projects.core.provider.dataStore)
    implementation(projects.core.provider.measurementProtocol)
    implementation(projects.core.provider.supabase)
    implementation(projects.core.utils)
    implementation(projects.core.user)
    // Why: screens :shared keeps to itself, since each native UI names the ones it draws.
    implementation(projects.feature.accountDetails)
    implementation(projects.feature.chapterStudy)
    implementation(projects.feature.chat)
    implementation(projects.feature.connectWatch)
    implementation(projects.feature.connectionTrouble)
    implementation(projects.feature.contactSupport)
    implementation(projects.feature.dayStudy)
    implementation(projects.feature.deleteNotes)
    implementation(projects.feature.deleteVersion)
    implementation(projects.feature.editProfile)
    implementation(projects.feature.loginSyncNudge)
    implementation(projects.feature.loginWarning)
    implementation(projects.feature.profile)
    implementation(projects.feature.verse.addNote)
    implementation(projects.feature.verse.annotations)

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.filekit.core)
    implementation(libs.koin.core)
    implementation(libs.ktor.client.core)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.room.runtime)
    implementation(libs.kermit)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.navigation3.runtime)
    implementation(libs.sentry)
    implementation(project.dependencies.platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.functions)

    testImplementation(projects.core.dayStudy.testing)
    testImplementation(kotlin("test"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}

// Why: the JSON both sides of the bridge are tested against, the C# app's tests included. As a relative input, the build
// cache finds the tests' result in any checkout.
class ContractFolder(
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val folder: File,
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> = listOf("-Dbridge.contract=${folder.path}")
}

tasks.test {
    jvmArgumentProviders.add(
        ContractFolder(
            rootProject.layout.projectDirectory
                .dir("windows/contract")
                .asFile,
        ),
    )
}

val localProperties = Properties().apply {
    providers
        .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText
        .orNull
        ?.let { text -> load(text.reader()) }
}

// Why: a file of the jar and not of BuildKonfig, whose class every platform's app would carry with the keys in it.
abstract class ReportingConfigTask : DefaultTask() {
    @get:Input
    abstract val values: MapProperty<String, String>

    @get:OutputDirectory
    abstract val folder: DirectoryProperty

    @TaskAction
    fun write() {
        // Why: not Properties.store, which writes the time and so would make a new jar on every build.
        val lines = values.get().toSortedMap().map { (key, value) -> "$key=$value\n" }
        folder
            .file("reporting.properties")
            .get()
            .asFile
            .writeText(lines.joinToString(separator = ""))
    }
}

val reportingConfig = tasks.register<ReportingConfigTask>("reportingConfig") {
    description = "Writes where the app that ships sends its analytics and its crash reports."
    values.put("measurementId", localProperties.getProperty("GA_MEASUREMENT_ID").orEmpty())
    values.put("apiSecret", localProperties.getProperty("GA_MEASUREMENT_API_SECRET").orEmpty())
    values.put("sentryDsn", localProperties.getProperty("SENTRY_DSN").orEmpty())
    values.put("appVersion", project.property("versionName").toString())
    folder.set(layout.buildDirectory.dir("generated/reporting"))
}

sourceSets.main {
    resources.srcDir(reportingConfig)
}

/*
 * Why: what only a development build has, from local.properties (docs/getting-started.md): the debug token App Check
 * lets it through by, and the secret it signs in to a test account with. Each file is beside the runtime and not in
 * it, which is all an installer takes, so no app that ships ever has either.
 */
abstract class DevelopmentFileTask : DefaultTask() {
    @get:Internal
    abstract val values: MapProperty<String, String>

    @get:Internal
    abstract val file: RegularFileProperty

    @TaskAction
    fun write() {
        val target = file.get().asFile
        val written = values.get()
        val isWhole = written.isNotEmpty() && written.values.none(String::isBlank)
        if (isWhole) {
            // Why: the task also runs by itself, before anything made the build folder.
            target.parentFile.mkdirs()
            target.writer().use { writer -> Properties().apply { putAll(written) }.store(writer, null) }
        } else {
            target.delete()
        }
    }
}

val appCheckDebug = tasks.register<DevelopmentFileTask>("appCheckDebug") {
    group = "distribution"
    description = "Writes what a development build proves itself to App Check with, out of the runtime that ships."
    values.put("appId", localProperties.getProperty("APP_CHECK_WINDOWS_APP_ID").orEmpty())
    values.put("apiKey", localProperties.getProperty("APP_CHECK_WINDOWS_API_KEY").orEmpty())
    values.put("debugToken", loadAppCheckDebugToken())
    file.set(layout.buildDirectory.file("app-check-debug.properties"))
}

val devSignIn = tasks.register<DevelopmentFileTask>("devSignIn") {
    group = "distribution"
    description = "Writes what a development build signs in to a test account with, out of the runtime that ships."
    values.put("secret", loadDevSignInSecret())
    file.set(layout.buildDirectory.file("dev-sign-in.properties"))
}

/*
 * Why: the modules keep unique jar names here, since :core:chapter_study and :feature:chapter_study both build
 * chapter_study-jvm.jar, and only jars (never class folders) can be in the class data archive that halves the start.
 */
tasks.register<Sync>("bridgeRuntime") {
    finalizedBy(appCheckDebug, devSignIn)
    group = "distribution"
    description = "Collects the jars the Windows app starts the bridge with into build/bridge-runtime."
    val jars = files(tasks.jar, configurations.runtimeClasspath)
    from(jars)
    from(sqliteLibrary) {
        include("natives/windows_x64/sqliteJni.dll")
        eachFile { path = name }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("bridge-runtime"))
    duplicatesStrategy = DuplicatesStrategy.FAIL
    val duplicatedNames = jars.elements.map { elements ->
        elements
            .map { element -> element.asFile }
            .groupBy { jar -> jar.name }
            .filterValues { sameName -> sameName.size > 1 }
            .keys
    }
    inputs.property("duplicatedNames", duplicatedNames)
    eachFile {
        if (name in duplicatedNames.get()) name = "${file.path.hashCode().toUInt().toString(radix = 16)}-$name"
    }
}

/*
 * Why: the installer carries its own Java, so nobody has to install one. Only what the bridge uses: `jdeps
 * --print-module-deps` lists the modules, all but the last three, which are only found by name at run time (the elliptic
 * curves of HTTPS, Windows' certificates, and the dates of every language but English).
 */
abstract class JavaRuntimeTask : DefaultTask() {
    @get:Nested
    abstract val launcher: Property<JavaLauncher>

    @get:Input
    abstract val modules: ListProperty<String>

    @get:Input
    abstract val languages: ListProperty<String>

    @get:OutputDirectory
    abstract val folder: DirectoryProperty

    @get:Inject
    abstract val execOperations: ExecOperations

    @get:Inject
    abstract val fileOperations: FileSystemOperations

    @TaskAction
    fun link() {
        // Why: jlink refuses a folder that exists, and Gradle makes the output's before the task runs.
        fileOperations.delete { delete(folder) }
        execOperations.exec {
            executable = launcher
                .get()
                .metadata
                .installationPath
                .file("bin/jlink")
                .asFile
                .path
            args(
                "--add-modules",
                modules.get().joinToString(separator = ","),
                "--include-locales=${languages.get().joinToString(separator = ",")}",
                // Why: the class data a version starts from until its own archive is made (see ClassArchive.cs).
                "--generate-cds-archive",
                "--no-header-files",
                "--no-man-pages",
                "--output",
                folder.get().asFile.path,
            )
        }
        // Why: Java's license, the GPL, asks every copy to say where its source is.
        folder
            .file("legal/SOURCE.txt")
            .get()
            .asFile
            .writeText(
                "The Java in this folder is Eclipse Temurin ${launcher.get().metadata.javaRuntimeVersion}, " +
                    "unmodified, with only some of its modules.\n" +
                    "Its source code: https://adoptium.net/temurin/releases and " +
                    "https://github.com/adoptium/jdk21u\n",
            )
    }
}

tasks.register<JavaRuntimeTask>("javaRuntime") {
    group = "distribution"
    description = "Makes the Java the Windows installer carries, with only the modules the bridge uses."
    launcher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(21))
            // Why: the notice in the package says whose Java it is.
            vendor.set(JvmVendorSpec.ADOPTIUM)
        },
    )
    modules.set(
        listOf(
            "java.base",
            "java.desktop",
            "java.instrument",
            "java.logging",
            "java.management",
            "java.prefs",
            "jdk.httpserver",
            "jdk.unsupported",
            "jdk.crypto.ec",
            "jdk.crypto.mscapi",
            "jdk.localedata",
        ),
    )
    languages.set(listOf("en", "pt", "es"))
    folder.set(layout.buildDirectory.dir("java-runtime"))
}

// CI runs every module's tests through `jvmTest`, the name Kotlin Multiplatform gives them
tasks.register("jvmTest") {
    group = "verification"
    description = "Runs the bridge's tests under the name CI runs every JVM test with."
    dependsOn(tasks.test)
}
