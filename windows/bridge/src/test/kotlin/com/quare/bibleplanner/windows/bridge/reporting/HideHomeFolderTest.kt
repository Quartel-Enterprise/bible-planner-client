package com.quare.bibleplanner.windows.bridge.reporting

import kotlin.test.Test
import kotlin.test.assertEquals

internal class HideHomeFolderTest {
    private lateinit var hideHomeFolder: HideHomeFolder

    @Test
    fun `GIVEN a path in the home folder WHEN hiding it THEN only the rest of the path stays`() {
        // Given
        prepareScenario()

        // When
        val text = hideHomeFolder("""Can't open C:\Users\someone\AppData\file.db""")

        // Then
        assertEquals("""Can't open ~\AppData\file.db""", text)
    }

    @Test
    fun `GIVEN a path in another case WHEN hiding it THEN the home folder is hidden`() {
        // Given
        prepareScenario()

        // When
        val text = hideHomeFolder("""c:\users\SOMEONE\file.db""")

        // Then
        assertEquals("""~\file.db""", text)
    }

    @Test
    fun `GIVEN a path with forward slashes WHEN hiding it THEN the home folder is hidden`() {
        // Given
        prepareScenario()

        // When
        val text = hideHomeFolder("file:///C:/Users/someone/file.db")

        // Then
        assertEquals("file:///~/file.db", text)
    }

    @Test
    fun `GIVEN both kinds of slash in one text WHEN hiding it THEN every one is hidden`() {
        // Given
        prepareScenario()

        // When
        val text = hideHomeFolder("""C:\Users\someone\a -> C:/Users/someone/b -> C:\Users\someone\c""")

        // Then
        assertEquals("""~\a -> ~/b -> ~\c""", text)
    }

    @Test
    fun `GIVEN a path escaped as in JSON WHEN hiding it THEN the home folder is hidden`() {
        // Given
        prepareScenario()

        // When
        val text = hideHomeFolder("""Unexpected JSON near "C:\\Users\\someone\\file.db"""")

        // Then
        assertEquals("""Unexpected JSON near "~\\file.db"""", text)
    }

    @Test
    fun `GIVEN a text without the home folder WHEN hiding it THEN it stays as it is`() {
        // Given
        prepareScenario()

        // When
        val text = hideHomeFolder("""D:\Books\file.db""")

        // Then
        assertEquals("""D:\Books\file.db""", text)
    }

    @Test
    fun `GIVEN a blank home folder WHEN hiding it THEN the text stays as it is`() {
        // Given
        prepareScenario(homeFolder = " ")

        // When
        val text = hideHomeFolder("""a b C:\Users\someone""")

        // Then
        assertEquals("""a b C:\Users\someone""", text)
    }

    private fun prepareScenario(homeFolder: String = """C:\Users\someone""") {
        hideHomeFolder = HideHomeFolder(homeFolder)
    }
}
