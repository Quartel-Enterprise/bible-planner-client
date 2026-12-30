package com.quare.bibleplanner.wear.connect

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiEvent
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiState
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals

class WearConnectScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchConnectUiEvent>()

    @Test
    fun `GIVEN a watch nobody connected WHEN tapping connect THEN asks for the account of the phone`() {
        // Given
        prepareScenario(WatchConnectUiState.Welcome(testAccounts = emptyList()))

        // When
        clickOn("Connect")

        // Then
        assertEquals(listOf<WatchConnectUiEvent>(WatchConnectUiEvent.OnConnectClick), events)
    }

    @Test
    fun `GIVEN a debug build with the secret WHEN tapping a test account THEN asks to sign in to it`() {
        // Given
        prepareScenario(WatchConnectUiState.Welcome(testAccounts = TestAccount.entries))

        // When
        clickOn("Test: Pro")

        // Then
        assertEquals(
            listOf<WatchConnectUiEvent>(WatchConnectUiEvent.OnTestAccountClick(TestAccount.PRO)),
            events,
        )
    }

    @Test
    fun `GIVEN a phone out of reach WHEN tapping its buttons THEN asks for a code or tries again`() {
        // Given
        prepareScenario(WatchConnectUiState.PhoneOutOfReach)

        // When
        clickOn("Use a code")
        clickOn("Try again")

        // Then
        assertEquals(
            listOf(
                WatchConnectUiEvent.OnUseCodeClick,
                WatchConnectUiEvent.OnRetryClick,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a code WHEN it is drawn THEN shows it whole on a small watch`() {
        // Given
        prepareScenario(
            WatchConnectUiState.Code(
                code = "482 913",
                validMinutes = 10,
            ),
        )

        // When
        compose.waitForIdle()

        // Then
        assertFitsRoundScreen("482 913")
        assertEquals(1, getLineCount("482 913"))
    }

    @Test
    fun `GIVEN a phone that shows its sign-in WHEN tapping the button THEN asks the phone again`() {
        // Given
        prepareScenario(WatchConnectUiState.PhoneSignedOut(isOpenedOnPhone = true))

        // When
        clickOn("Try again")

        // Then
        assertEquals(listOf<WatchConnectUiEvent>(WatchConnectUiEvent.OnRetryClick), events)
    }

    @Test
    fun `GIVEN a code on its way WHEN it is drawn THEN says so instead of naming the phone`() {
        // Given
        prepareScenario(WatchConnectUiState.GettingCode)

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Getting a code…").assertIsDisplayed()
    }

    private fun getLineCount(text: String): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout ->
            getLayout(layouts)
        }
        return layouts.single().lineCount
    }

    private fun prepareScenario(state: WatchConnectUiState) {
        setScreen {
            WearConnectScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }
}
