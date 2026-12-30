package com.quare.bibleplanner.android.designsystem.list

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

internal class RepeatOnLayoutChangeTest {
    private var layoutChangeCount = 0
    private var scrollCount = 0

    @Test
    fun `GIVEN a scroll stopped by a layout change WHEN repeating THEN it runs again in the new layout`() =
        runBlocking {
            // Given
            val scroll: suspend () -> Unit = {
                if (scrollCount++ == 0) {
                    layoutChangeCount++
                    throw CancellationException()
                }
            }

            // When
            repeatOnLayoutChange(
                getLayoutChangeCount = { layoutChangeCount },
                awaitLayout = {},
                scroll = scroll,
            )

            // Then
            assertEquals(2, scrollCount)
        }

    @Test
    fun `GIVEN a scroll stopped by the reader WHEN repeating THEN it stays stopped and the caller goes on`() =
        runBlocking {
            // Given
            val scroll: suspend () -> Unit = {
                scrollCount++
                throw CancellationException()
            }

            // When
            repeatOnLayoutChange(
                getLayoutChangeCount = { layoutChangeCount },
                awaitLayout = {},
                scroll = scroll,
            )

            // Then
            assertEquals(1, scrollCount)
        }

    @Test
    fun `GIVEN a layout that changed before the scroll WHEN the reader stops it THEN it stays stopped`() = runBlocking {
        // Given
        val awaitLayout: suspend () -> Unit = { layoutChangeCount++ }

        // When
        repeatOnLayoutChange(
            getLayoutChangeCount = { layoutChangeCount },
            awaitLayout = awaitLayout,
        ) {
            scrollCount++
            throw CancellationException()
        }

        // Then
        assertEquals(1, scrollCount)
    }

    @Test
    fun `GIVEN the caller leaves WHEN the scroll is cancelled THEN nothing after it runs`() = runBlocking {
        // Given
        var hasGoneOn = false
        val caller = launch {
            repeatOnLayoutChange(
                getLayoutChangeCount = { layoutChangeCount },
                awaitLayout = {},
            ) { Job().join() }
            hasGoneOn = true
        }
        yield()

        // When
        caller.cancelAndJoin()

        // Then
        assertFalse(hasGoneOn)
    }
}
