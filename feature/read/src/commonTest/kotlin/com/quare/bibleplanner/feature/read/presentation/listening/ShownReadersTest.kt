package com.quare.bibleplanner.feature.read.presentation.listening

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ShownReadersTest {
    private val shownReaders = ShownReaders()

    @Test
    fun `GIVEN no reader reported WHEN reading THEN none is shown`() {
        // Given
        val readers = shownReaders

        // When
        val isAnyShown = readers.isAnyShown

        // Then
        assertFalse(isAnyShown)
    }

    @Test
    fun `GIVEN no reader shown WHEN a reader shows THEN one is shown`() {
        // Given
        val readers = shownReaders

        // When
        readers.show()

        // Then
        assertTrue(readers.isAnyShown)
    }

    @Test
    fun `GIVEN a reader shown WHEN it hides THEN none is shown`() {
        // Given
        shownReaders.show()

        // When
        shownReaders.hide()

        // Then
        assertFalse(shownReaders.isAnyShown)
    }

    @Test
    fun `GIVEN two readers shown at once WHEN one hides THEN one is still shown`() {
        // Given
        shownReaders.show()
        shownReaders.show()

        // When
        shownReaders.hide()

        // Then
        assertTrue(shownReaders.isAnyShown)
    }

    @Test
    fun `GIVEN two readers shown at once WHEN both hide THEN none is shown`() {
        // Given
        shownReaders.show()
        shownReaders.show()

        // When
        repeat(2) { shownReaders.hide() }

        // Then
        assertFalse(shownReaders.isAnyShown)
    }

    @Test
    fun `GIVEN more hides than shows WHEN a reader shows THEN one is shown`() {
        // Given
        shownReaders.show()
        repeat(3) { shownReaders.hide() }

        // When
        shownReaders.show()

        // Then
        assertTrue(shownReaders.isAnyShown)
    }

    @Test
    fun `GIVEN more hides than shows WHEN that reader hides THEN none is shown`() {
        // Given
        repeat(2) { shownReaders.hide() }
        shownReaders.show()

        // When
        shownReaders.hide()

        // Then
        assertFalse(shownReaders.isAnyShown)
    }

    @Test
    fun `GIVEN an observer WHEN two readers show and hide THEN it only sees the changes`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            val emitted = mutableListOf<Boolean>()
            backgroundScope.launch { shownReaders.observeIsAnyShown().collect(emitted::add) }

            // When
            shownReaders.show()
            shownReaders.show()
            shownReaders.hide()
            shownReaders.hide()

            // Then
            assertEquals(listOf(false, true, false), emitted)
        }

    @Test
    fun `GIVEN an observer and none shown WHEN hiding again THEN it sees nothing new`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            val emitted = mutableListOf<Boolean>()
            backgroundScope.launch { shownReaders.observeIsAnyShown().collect(emitted::add) }

            // When
            repeat(2) { shownReaders.hide() }

            // Then
            assertEquals(listOf(false), emitted)
        }
}
