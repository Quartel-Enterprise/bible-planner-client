package com.quare.bibleplanner.android.feature.bookdetails.cover

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.quare.bibleplanner.android.designsystem.cover.CoverCompositionStore
import com.quare.bibleplanner.android.designsystem.cover.LocalCoverCompositionStore
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
)
internal class RememberBookPageCoverTest {
    @get:Rule
    val compose = createComposeRule()

    private val files = MutableStateFlow<CoverAnimation?>(null)
    private val brokenFiles = CoverAnimation(
        coloredJson = "not an animation",
        greyJson = "not an animation",
    )
    private var isFinalePlaying by mutableStateOf(false)
    private var fails = 0

    @Test
    fun `GIVEN a finale whose cover is on its way WHEN the files come broken THEN only then the cover failed`() {
        // Given
        isFinalePlaying = true
        showPage()
        val failsBeforeTheFiles = fails

        // When
        files.value = brokenFiles
        compose.waitForIdle()

        // Then
        assertEquals(0, failsBeforeTheFiles)
        assertEquals(1, fails)
    }

    @Test
    fun `GIVEN a cover that failed long before WHEN its finale is asked for THEN the page tells it then`() {
        // Given
        files.value = brokenFiles
        showPage()
        val failsBeforeTheFinale = fails

        // When
        isFinalePlaying = true
        compose.waitForIdle()

        // Then
        assertEquals(0, failsBeforeTheFinale)
        assertEquals(1, fails)
    }

    private fun showPage() {
        val store = CoverCompositionStore(
            observeCover = { _, _ -> files },
            dispatcher = Dispatchers.Unconfined,
        )
        compose.setContent {
            CompositionLocalProvider(LocalCoverCompositionStore provides store) {
                rememberBookPageCover(
                    state = createState(),
                    onCoverFail = { fails++ },
                )
            }
        }
        compose.waitForIdle()
    }

    private fun createState(): BookDetailsUiState = BookDetailsUiState.Success(
        id = BookId.RUT,
        chapters = emptyList(),
        progress = 1f,
        readChaptersCount = 4,
        totalChaptersCount = 4,
        readPercentage = 100,
        areAllChaptersRead = true,
        isFavorite = false,
        bookGroup = BookGroup.HistoricalBooks,
        isSynopsisExpanded = false,
        isConfirmingUnmarkAll = false,
        cover = BookCoverPresentationModel(
            readShare = 1f,
            isCheckVisible = true,
            isFinaleVisible = false,
        ),
        areCoverAnimationsEnabled = true,
        coverPassages = emptyList(),
        isFinalePlaying = isFinalePlaying,
    )
}
