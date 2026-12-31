plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.room"
    }

    jvm()
    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.model)
            implementation(projects.core.utils)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Room
            implementation(libs.androidx.room.runtime)
            // Why: executeSQL, the one call that runs a statement on every target; the web's execSQL suspends and the
            // others' doesn't, so neither is in common code.
            implementation(libs.androidx.sqlite.async)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }

        androidMain.dependencies {
            // Framework SQLite driver: relies on the OS-provided SQLite so the
            // Android app does not ship/load the bundled libsqliteJni.so native
            // library, which can be missing when an AAB ABI split fails to install.
            implementation(libs.androidx.sqlite.framework)
        }

        appleMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }

        jvmMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }

        webMain.dependencies {
            implementation(libs.androidx.sqlite.web)
            implementation(libs.kotlinx.browser)
            implementation(npm("bibleplanner-sqlite-worker", layout.projectDirectory.dir("web-worker").asFile))
        }

        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

// Skip iOS compilation during ktlint to avoid requiring KSP-generated code for iOS
// iOS KSP tasks may be skipped in CI without native toolchains, causing compilation failures
afterEvaluate {
    // Disable iOS compilation tasks when skipIosBuild property is set
    // This is used during ktlint to avoid native toolchain requirements
    val skipIosBuild = project.findProperty("skipIosBuild") == "true"

    if (skipIosBuild) {
        tasks
            .matching {
                it.name.startsWith("compileKotlinIos")
            }.configureEach {
                enabled = false
            }
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

/*
 * Why: Room splits the generated onValidateSchema every 300 statements, which kept every table of AppDatabase in one
 * suspend function, at the JVM's 64 KB method limit: one more failed the jvm and Android compile with "Method too
 * large". At 100 statements a new table adds a function instead of growing one (measured when this was added, with 32
 * tables: three functions of 9 to 13 KB). SchemaValidationSplitTest fails if a Room release stops taking the option.
 */
ksp {
    arg("room.validationSplitSize", "100")
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspMacosArm64", libs.androidx.room.compiler)
    add("kspWatchosArm64", libs.androidx.room.compiler)
    add("kspWatchosSimulatorArm64", libs.androidx.room.compiler)
    add("kspWatchosDeviceArm64", libs.androidx.room.compiler)
    add("kspJvm", libs.androidx.room.compiler)
    add("kspJs", libs.androidx.room.compiler)
}
