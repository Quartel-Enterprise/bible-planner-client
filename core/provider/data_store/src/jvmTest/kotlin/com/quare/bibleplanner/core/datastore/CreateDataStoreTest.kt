package com.quare.bibleplanner.core.datastore

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class CreateDataStoreTest {
    private val themeKey = stringPreferencesKey("theme")
    private lateinit var sandbox: File
    private lateinit var originalUserHome: String
    private lateinit var originalUserDir: String
    private lateinit var originalOsName: String

    @BeforeTest
    fun setUp() {
        sandbox = Files.createTempDirectory("datastore").toFile()
        originalUserHome = System.getProperty(USER_HOME)
        originalUserDir = System.getProperty(USER_DIR)
        originalOsName = System.getProperty(OS_NAME)
    }

    @AfterTest
    fun tearDown() {
        System.setProperty(USER_HOME, originalUserHome)
        System.setProperty(USER_DIR, originalUserDir)
        System.setProperty(OS_NAME, originalOsName)
        sandbox.deleteRecursively()
    }

    @Test
    fun `GIVEN a directory WHEN creating the common data store THEN persists the preferences file in it`() = runTest {
        // Given
        val dataStore = createCommonDataStore(DATA_STORE_NAME) { fileName -> File(sandbox, fileName).absolutePath }

        // When
        dataStore.write(
            key = themeKey,
            value = "dark",
        )

        // Then
        assertTrue(File(sandbox, DATA_STORE_FILE_NAME).exists())
        assertEquals("dark", dataStore.read(themeKey))
    }

    @Test
    fun `GIVEN legacy preferences in the working directory WHEN creating the data store THEN moves them`() = runTest {
        // Given
        val workingDirectory = File(sandbox, "working").apply { mkdirs() }
        val legacyStore =
            createCommonDataStore(DATA_STORE_NAME) { fileName -> File(workingDirectory, fileName).absolutePath }
        legacyStore.write(
            key = themeKey,
            value = "light",
        )
        // Why: APPDATA (Windows) and XDG_DATA_HOME (Linux) win over user.home, so the test would write to the real one.
        System.setProperty(OS_NAME, "Mac OS X")
        System.setProperty(USER_HOME, File(sandbox, "home").absolutePath)
        System.setProperty(USER_DIR, workingDirectory.absolutePath)

        // When
        val dataStore = createDataStore(
            name = DATA_STORE_NAME,
            isRefetchable = false,
        )

        // Then
        assertEquals("light", dataStore.read(themeKey))
        assertFalse(File(workingDirectory, DATA_STORE_FILE_NAME).exists())
    }

    private companion object {
        const val USER_HOME = "user.home"
        const val USER_DIR = "user.dir"
        const val OS_NAME = "os.name"
        const val DATA_STORE_NAME = "prefs"
        const val DATA_STORE_FILE_NAME = "prefs.preferences_pb"
    }
}
