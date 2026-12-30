package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckDebugConfig
import java.io.File
import java.util.Properties
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ReadAppCheckDebugConfigTest {
    private val values = mapOf(
        "appId" to "1:123:web:abc",
        "apiKey" to "fake-key",
        "debugToken" to "fake-debug-token",
    )
    private lateinit var folder: File

    @BeforeTest
    fun setUp() {
        folder = createTempDirectory("app-check").toFile()
    }

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `GIVEN no path WHEN reading THEN there is no config`() {
        // Given
        val path: String? = null

        // When
        val config = readAppCheckDebugConfigOrNull(path)

        // Then
        assertNull(config)
    }

    @Test
    fun `GIVEN a path without a file WHEN reading THEN there is no config`() {
        // Given
        val path = File(folder, "missing.properties").path

        // When
        val config = readAppCheckDebugConfigOrNull(path)

        // Then
        assertNull(config)
    }

    @Test
    fun `GIVEN a file with every value WHEN reading THEN has them`() {
        // Given
        val path = writeFile(values)

        // When
        val config = readAppCheckDebugConfigOrNull(path)

        // Then
        assertEquals(
            AppCheckDebugConfig(
                appId = "1:123:web:abc",
                apiKey = "fake-key",
                debugToken = "fake-debug-token",
            ),
            config,
        )
    }

    @Test
    fun `GIVEN files missing one of the values WHEN reading THEN there is no config`() {
        // Given
        val paths = values.keys.map { key -> writeFile(values - key) }

        // When
        val configs = paths.mapNotNull(::readAppCheckDebugConfigOrNull)

        // Then
        assertEquals(emptyList(), configs)
    }

    @Test
    fun `GIVEN files with one of the values blank WHEN reading THEN there is no config`() {
        // Given
        val paths = values.keys.map { key -> writeFile(values + (key to "  ")) }

        // When
        val configs = paths.mapNotNull(::readAppCheckDebugConfigOrNull)

        // Then
        assertEquals(emptyList(), configs)
    }

    @Test
    fun `GIVEN a file with a broken escape WHEN reading THEN there is no config`() {
        // Given
        val file = File(folder, "broken.properties").apply { writeText("appId=\\u12") }

        // When
        val config = readAppCheckDebugConfigOrNull(file.path)

        // Then
        assertNull(config)
    }

    private fun writeFile(values: Map<String, String>): String {
        val file = createTempFile(folder.toPath()).toFile()
        file.writer().use { writer -> Properties().apply { putAll(values) }.store(writer, null) }
        return file.path
    }
}
