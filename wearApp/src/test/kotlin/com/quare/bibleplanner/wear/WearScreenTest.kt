package com.quare.bibleplanner.wear

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.wear.compose.material3.AppScaffold
import com.quare.bibleplanner.wear.theme.WearTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/*
 * Why: a screen drawn as on a small round watch, in English. The app's own Application starts Firebase and Koin, which
 * a screen on its own doesn't need.
 */
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "en-rUS-w192dp-h192dp-small-notlong-round-watch-xhdpi",
)
abstract class WearScreenTest {
    @get:Rule
    val compose = createComposeRule()

    protected fun setScreen(content: @Composable () -> Unit) {
        compose.setContent {
            WearTheme {
                AppScaffold { content() }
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
}
