package com.quare.bibleplanner.android.designsystem.fold

import android.app.Application
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.layout.BoundedDialog
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "w840dp-h700dp-land-mdpi",
)
internal class FoldHalfDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private val bookFold = WindowFold(
        bounds = IntRect(
            left = 420,
            top = 0,
            right = 420,
            bottom = 700,
        ),
        orientation = WindowFoldOrientation.VERTICAL,
        isHalfOpened = true,
    )
    private var fold by mutableStateOf<WindowFold?>(null)

    @Test
    fun `GIVEN a book fold WHEN a bounded dialog opens THEN its window is the half after the hinge`() {
        // Given
        fold = bookFold

        // When
        openDialog()

        // Then
        assertEquals(420, getAttributes().width)
        assertEquals(210, getAttributes().x)
    }

    @Test
    fun `GIVEN a dialog in one half WHEN the device opens flat THEN its window fills the screen again`() {
        // Given
        fold = bookFold
        openDialog()

        // When
        fold = null
        compose.waitForIdle()

        // Then
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, getAttributes().width)
        assertEquals(0, getAttributes().x)
    }

    @Test
    fun `GIVEN a window with no fold WHEN a bounded dialog opens THEN its window fills the screen`() {
        // Given
        fold = null

        // When
        openDialog()

        // Then
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, getAttributes().width)
        assertEquals(0, getAttributes().x)
    }

    private fun openDialog() {
        compose.setContent {
            CompositionLocalProvider(LocalWindowFold provides fold) {
                BoundedDialog(
                    onDismissRequest = {},
                    maxWidth = 560.dp,
                ) {
                    Box(modifier = Modifier.size(100.dp))
                }
            }
        }
        compose.waitForIdle()
    }

    private fun getAttributes(): WindowManager.LayoutParams =
        checkNotNull(ShadowDialog.getLatestDialog().window).attributes
}
