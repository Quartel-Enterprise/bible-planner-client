package com.quare.bibleplanner.wear.version

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionGroupModel
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionModel
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionUiEvent
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionUiState
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals

class WearBibleVersionScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchBibleVersionUiEvent>()

    @Test
    fun `GIVEN the versions WHEN they are drawn THEN marks the current one under its language`() {
        // Given
        prepareScenario(loaded(isSyncEnabled = true))

        // When
        scrollTo("WEB")

        // Then
        compose.onNodeWithText("WEB").assertIsSelected()
        scrollTo("Portuguese (Brazil)")
        compose.onNodeWithText("Portuguese (Brazil)").assertIsDisplayed()
    }

    @Test
    fun `GIVEN the versions WHEN tapping another one THEN picks it`() {
        // Given
        prepareScenario(loaded(isSyncEnabled = true))

        // When
        scrollTo("ACF")
        clickOn("ACF")

        // Then
        assertEquals(listOf<WatchBibleVersionUiEvent>(WatchBibleVersionUiEvent.OnVersionClick("ACF")), events)
    }

    @Test
    fun `GIVEN the sync off WHEN tapping its switch THEN says it is only this watch and asks for it on`() {
        // Given
        prepareScenario(loaded(isSyncEnabled = false))
        scrollTo("Sync across devices")
        compose.onNode(isToggleable() and hasText("Only on this watch")).assertIsOff()

        // When
        clickOn("Sync across devices")

        // Then
        assertEquals(
            listOf<WatchBibleVersionUiEvent>(WatchBibleVersionUiEvent.OnSyncToggle(isNewValueOn = true)),
            events,
        )
    }

    @Test
    fun `GIVEN no list and no connection WHEN tapping try again THEN asks for the list`() {
        // Given
        prepareScenario(WatchBibleVersionUiState.NoConnection)

        // When
        clickOn("Try again")

        // Then
        assertEquals(listOf<WatchBibleVersionUiEvent>(WatchBibleVersionUiEvent.OnRetryClick), events)
    }

    private fun loaded(isSyncEnabled: Boolean): WatchBibleVersionUiState = WatchBibleVersionUiState.Loaded(
        groups = listOf(
            WatchBibleVersionGroupModel(
                language = Language.ENGLISH,
                versions = listOf(
                    WatchBibleVersionModel(
                        id = "WEB",
                        name = "World English Bible",
                        isSelected = true,
                    ),
                ),
            ),
            WatchBibleVersionGroupModel(
                language = Language.PORTUGUESE_BRAZIL,
                versions = listOf(
                    WatchBibleVersionModel(
                        id = "ACF",
                        name = "Almeida Corrigida Fiel",
                        isSelected = false,
                    ),
                ),
            ),
        ),
        isSyncEnabled = isSyncEnabled,
    )

    private fun prepareScenario(state: WatchBibleVersionUiState) {
        setScreen {
            WearBibleVersionScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }
}
