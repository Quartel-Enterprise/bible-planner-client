package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareMethod
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class EpisodeLinkShareFeedbackTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var feedback: EpisodeLinkShareFeedback
    private lateinit var messages: MutableList<AppSnackbarMessage>

    @Test
    fun `GIVEN a copied link WHEN reporting it THEN the root snackbar says it was copied`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        feedback.onShared(EpisodeLinkShareMethod.CLIPBOARD)

        // Then
        val message = assertIs<AppSnackbarMessage.Resource>(messages.single())
        assertEquals("episode_link_copied", message.key)
    }

    @Test
    fun `GIVEN a link handed to the share sheet WHEN reporting it THEN shows no message`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        feedback.onShared(EpisodeLinkShareMethod.SHARE_SHEET)

        // Then
        assertTrue(messages.isEmpty())
    }

    private fun TestScope.prepareScenario() {
        messages = mutableListOf()
        val appSnackbarController = AppSnackbarController()
        backgroundScope.launch { appSnackbarController.messages.collect { message -> messages += message } }
        feedback = EpisodeLinkShareFeedback(appSnackbarController)
    }
}
