package com.quare.bibleplanner.wear.component

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.wear.compose.material3.ButtonDefaults
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EdgeButtonScreenTest : WearScreenTest() {
    @Test
    fun `GIVEN the largest text WHEN a short label is drawn THEN it takes one line`() {
        // Given
        prepareScenario("Mark read")

        // When
        val layout = getTextLayout("Mark read")

        // Then
        assertEquals(1, layout.lineCount)
    }

    // Why: the button narrows toward its bottom, so a second line has only the width the library leaves it, 75 dp here.
    @Test
    fun `GIVEN the largest text WHEN a label needs two lines THEN it stays inside the shape of the button`() {
        // Given
        prepareScenario("Marcar como lido")

        // When
        val width = getBounds("Marcar como lido").width

        // Then
        assertTrue(
            actual = width <= 75.dp,
            message = "The label is $width wide",
        )
    }

    private fun prepareScenario(buttonText: String) {
        setScreen(fontScale = 1.24f) {
            EdgeButtonScreen(
                buttonText = buttonText,
                buttonColors = ButtonDefaults.buttonColors(),
                isCrownScrollEnabled = false,
                onButtonClick = {},
                content = {},
            )
        }
    }
}
