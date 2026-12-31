package com.quare.bibleplanner.android.feature.bookdetails.cover

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.CancellationException
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
)
internal class RememberIsFinaleStartedTest {
    @get:Rule
    val compose = createComposeRule()

    private var isFinalePlaying by mutableStateOf(false)
    private var isCoverOpen by mutableStateOf(false)
    private var isScrollInterrupted = false
    private var scrolls = 0
    private var isStarted = false

    @Test
    fun `GIVEN a page scrolled down WHEN its finale comes THEN the page goes to its top and the finale starts there`() {
        // Given
        showPage()

        // When
        isFinalePlaying = true
        compose.waitForIdle()

        // Then
        assertEquals(1, scrolls)
        assertTrue(isStarted)
    }

    @Test
    fun `GIVEN a finger that stops the way to the top WHEN the cover opens later THEN the finale only starts then`() {
        // Given
        isScrollInterrupted = true
        showPage()
        isFinalePlaying = true
        compose.waitForIdle()
        val wasStartedWithCoverFolded = isStarted

        // When
        isCoverOpen = true
        compose.waitForIdle()

        // Then
        assertFalse(wasStartedWithCoverFolded)
        assertTrue(isStarted)
    }

    @Test
    fun `GIVEN a finale that started WHEN the person scrolls away THEN it goes on`() {
        // Given
        showPage()
        isFinalePlaying = true
        compose.waitForIdle()

        // When
        isCoverOpen = false
        compose.waitForIdle()

        // Then
        assertTrue(isStarted)
    }

    @Test
    fun `GIVEN a finale that ended WHEN it plays again from further down THEN it waits for the top again`() {
        // Given
        showPage()
        isFinalePlaying = true
        compose.waitForIdle()
        isFinalePlaying = false
        isCoverOpen = false
        isScrollInterrupted = true
        compose.waitForIdle()

        // When
        isFinalePlaying = true
        compose.waitForIdle()

        // Then
        assertEquals(2, scrolls)
        assertFalse(isStarted)
    }

    private fun showPage() {
        compose.setContent {
            isStarted = rememberIsFinaleStarted(
                isFinalePlaying = isFinalePlaying,
                isCoverOpen = { isCoverOpen },
                scrollToTop = {
                    scrolls++
                    if (isScrollInterrupted) throw CancellationException("A finger is on the page")
                    isCoverOpen = true
                },
            )
        }
    }
}
