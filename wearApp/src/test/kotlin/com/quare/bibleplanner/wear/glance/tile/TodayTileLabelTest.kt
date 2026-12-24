package com.quare.bibleplanner.wear.glance.tile

import android.app.Application
import android.graphics.Paint
import android.graphics.Typeface
import com.quare.bibleplanner.wear.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertTrue

/*
 * Why: the Tile's button has one line and cuts what doesn't fit. On a 192 dp watch it is 52% of the screen wide, less 8 dp
 * on each side (EdgeButton in ProtoLayout Material 3), and a Tile doesn't tell a test that it cut a text.
 * The user's text size doesn't count: that button draws its text with scalable = false.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [35],
    application = Application::class,
)
class TodayTileLabelTest {
    private val labelWidth = 84f
    private val labelPaint = Paint().apply {
        textSize = 15f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        letterSpacing = 0.03f
    }

    @Test
    fun `GIVEN every language WHEN the text of the button is measured THEN it fits the Tile of a small watch`() {
        // Given
        val languages = listOf("en-rUS", "pt-rBR", "es")

        // When
        val widths = languages.associateWith { language ->
            RuntimeEnvironment.setQualifiers(language)
            val label = RuntimeEnvironment.getApplication().getString(R.string.wear_mark_as_read_short)
            labelPaint.measureText(label)
        }

        // Then
        assertTrue(
            actual = widths.values.all { width -> width <= labelWidth },
            message = "The button has $labelWidth dp: $widths",
        )
    }
}
