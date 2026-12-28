package com.quare.bibleplanner.wear

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.TimeText
import com.quare.bibleplanner.wear.theme.WearTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.test.assertTrue

/*
 * Why: a screen drawn as on a small round watch, in English. The app's own Application starts Firebase and Koin, which
 * a screen on its own doesn't need. Native graphics measure the text for real; the default gives every text the same size.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "en-rUS-w192dp-h192dp-small-notlong-round-watch-xhdpi",
)
abstract class WearScreenTest {
    @get:Rule
    val compose = createComposeRule()

    // Why: the scale is set inside the content, since Robolectric's own doesn't reach an activity already running.
    protected fun setScreen(
        fontScale: Float = 1f,
        timeText: @Composable () -> Unit = { TimeText() },
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                WearTheme {
                    AppScaffold(timeText = timeText) { content() }
                }
            }
        }
    }

    protected fun clickOn(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    protected fun scrollTo(text: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    }

    // Why: a round screen has no corners, so a text can be inside its square and still be cut by the edge.
    protected fun assertFitsRoundScreen(text: String) {
        val root = compose.onRoot().getBoundsInRoot()
        val centerX = root.width.value / 2
        val centerY = root.height.value / 2
        val radius = min(centerX, centerY)
        val bounds = getBounds(text)
        val farthestX = max(abs(bounds.left.value - centerX), abs(bounds.right.value - centerX))
        val farthestY = max(abs(bounds.top.value - centerY), abs(bounds.bottom.value - centerY))
        assertTrue(
            actual = hypot(farthestX, farthestY) <= radius,
            message = "\"$text\" is cut by the edge of the screen: $bounds",
        )
    }

    // Why: EdgeButton shrinks to what the list leaves it, and fades its text out below 38 dp, though the text is still found.
    protected fun assertKeepsItsText(buttonText: String) {
        val height = compose
            .onNode(hasText(buttonText) and hasClickAction())
            .getBoundsInRoot()
            .height
        assertTrue(
            actual = height >= 38.dp,
            message = "\"$buttonText\" is $height tall",
        )
    }

    protected fun getBounds(text: String): DpRect = compose.onNodeWithText(text).getBoundsInRoot()

    protected fun getTextLayout(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText(text)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout -> getLayout(layouts) }
        return layouts.single()
    }

    protected fun getButtonBounds(text: String): DpRect = compose
        .onNode(hasText(text) and hasClickAction())
        .getBoundsInRoot()
}
