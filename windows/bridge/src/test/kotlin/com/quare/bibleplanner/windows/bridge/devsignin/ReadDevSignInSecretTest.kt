package com.quare.bibleplanner.windows.bridge.devsignin

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ReadDevSignInSecretTest {
    private lateinit var folder: File

    @BeforeTest
    fun setUp() {
        folder = createTempDirectory("dev-sign-in").toFile()
    }

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `GIVEN no path WHEN reading the secret THEN there is none`() {
        // Given
        val path: String? = null

        // When
        val result = runCatching { readDevSignInSecretOrNull(path) }

        // Then
        assertEquals(Result.success<String?>(null), result)
    }

    @Test
    fun `GIVEN a path without a file WHEN reading the secret THEN there is none`() {
        // Given
        val path = File(folder, "missing.properties").path

        // When
        val result = runCatching { readDevSignInSecretOrNull(path) }

        // Then
        assertEquals(Result.success<String?>(null), result)
    }

    @Test
    fun `GIVEN the path of a folder WHEN reading the secret THEN there is none`() {
        // Given
        val path = folder.path

        // When
        val result = runCatching { readDevSignInSecretOrNull(path) }

        // Then
        assertEquals(Result.success<String?>(null), result)
    }

    @Test
    fun `GIVEN a file without the secret key WHEN reading the secret THEN there is none`() {
        // Given
        val path = writeFile("other=made-up-value\n")

        // When
        val secret = readDevSignInSecretOrNull(path)

        // Then
        assertNull(secret)
    }

    @Test
    fun `GIVEN an empty file WHEN reading the secret THEN there is none`() {
        // Given
        val path = writeFile("")

        // When
        val secret = readDevSignInSecretOrNull(path)

        // Then
        assertNull(secret)
    }

    @Test
    fun `GIVEN a secret without a value WHEN reading the secret THEN there is none`() {
        // Given
        val path = writeFile("secret=\n")

        // When
        val secret = readDevSignInSecretOrNull(path)

        // Then
        assertNull(secret)
    }

    @Test
    fun `GIVEN a secret of spaces only WHEN reading the secret THEN there is none`() {
        // Given
        // An escaped space and a tab: the properties format keeps both in the value.
        val path = writeFile("secret=\\ \\t \n")

        // When
        val secret = readDevSignInSecretOrNull(path)

        // Then
        assertNull(secret)
    }

    @Test
    fun `GIVEN a file with the secret WHEN reading the secret THEN has it`() {
        // Given
        val path = writeFile("secret=made-up-secret\n")

        // When
        val secret = readDevSignInSecretOrNull(path)

        // Then
        assertEquals("made-up-secret", secret)
    }

    @Test
    fun `GIVEN a secret with spaces around it WHEN reading the secret THEN has it trimmed`() {
        // Given
        val path = writeFile("secret = \\ made-up-secret \\t \n")

        // When
        val secret = readDevSignInSecretOrNull(path)

        // Then
        assertEquals("made-up-secret", secret)
    }

    @Test
    fun `GIVEN the secret among other keys WHEN reading the secret THEN has only its value`() {
        // Given
        val path = writeFile("# written by Gradle\nother=another-value\nsecret=made-up-secret\nsecrets=not-this\n")

        // When
        val secret = readDevSignInSecretOrNull(path)

        // Then
        assertEquals("made-up-secret", secret)
    }

    @Test
    fun `GIVEN a file that is not valid properties WHEN reading the secret THEN there is none`() {
        // Given
        // A broken unicode escape makes the properties parser throw.
        val path = writeFile("secret=\\uZZZZ\n")

        // When
        val result = runCatching { readDevSignInSecretOrNull(path) }

        // Then
        assertEquals(Result.success<String?>(null), result)
    }

    private fun writeFile(content: String): String = File(folder, "dev-sign-in.properties")
        .apply { writeText(content) }
        .path
}
