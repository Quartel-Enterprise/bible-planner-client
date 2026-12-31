package com.quare.bibleplanner.android.designsystem.cover

import android.app.Application
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
)
internal class CoverCompositionStoreTest {
    private val cover = MutableStateFlow<CoverAnimation?>(sampleCoverAnimation)

    @Test
    fun `GIVEN a cover shown before WHEN it comes back THEN it is there at once and is not parsed again`() = runTest {
        // Given
        val store = createStore()
        val shown = store.observeRuth()

        // When
        val parsed = store.getParsedOrNull(
            bookId = BookId.RUT,
            kind = CoverKind.BOOK,
        )
        val shownAgain = store.observeRuth()

        // Then
        assertNotNull(shown)
        assertSame(shown, parsed)
        assertSame(shown, shownAgain)
    }

    @Test
    fun `GIVEN a cover shown before WHEN a new version of it comes THEN the new one is parsed`() = runTest {
        // Given
        val store = createStore()
        val shown = store.observeRuth()

        // When
        cover.value = sampleCoverAnimation.copy(greyJson = sampleCoverAnimation.coloredJson)
        val newVersion = store.observeRuth()

        // Then
        assertNotNull(newVersion)
        assertNotSame(shown, newVersion)
    }

    @Test
    fun `GIVEN no cover on the device WHEN observing it THEN there is none and nothing failed`() = runTest {
        // Given
        cover.value = null

        // When
        val deviceCover = createStore().observeRuthOnDevice()

        // Then
        assertNull(deviceCover.compositions)
        assertFalse(deviceCover.isUnreadable)
    }

    @Test
    fun `GIVEN files that are no animation WHEN observing their cover THEN it cannot be read`() = runTest {
        // Given
        val store = createStore()
        val brokenCovers = listOf(
            sampleCoverAnimation.copy(greyJson = "not an animation"),
            sampleCoverAnimation.copy(coloredJson = sampleCoverAnimation.coloredJson.dropLast(CUT_CHARACTERS)),
            sampleCoverAnimation.copy(coloredJson = "{}"),
        )

        // When
        val deviceCovers = brokenCovers.map { brokenCover ->
            cover.value = brokenCover
            store.observeRuthOnDevice()
        }

        // Then
        deviceCovers.forEach { deviceCover ->
            assertNull(deviceCover.compositions)
            assertTrue(deviceCover.isUnreadable)
        }
    }

    @Test
    fun `GIVEN a cover that cannot be read WHEN a good version of it comes THEN it is drawn`() = runTest {
        // Given
        val store = createStore()
        cover.value = sampleCoverAnimation.copy(coloredJson = "not an animation")
        store.observeRuthOnDevice()

        // When
        cover.value = sampleCoverAnimation
        val deviceCover = store.observeRuthOnDevice()

        // Then
        assertNotNull(deviceCover.compositions)
        assertFalse(deviceCover.isUnreadable)
    }

    @Test
    fun `GIVEN a cover of a book shown WHEN every series shows its own THEN that of the book is there`() = runTest {
        // Given
        val store = createStore()
        val shown = store.observeRuth()

        // When
        BookId.entries.forEach { bookId ->
            store
                .observe(
                    bookId = bookId,
                    kind = CoverKind.SERIES,
                ).first()
        }

        // Then
        val parsed = store.getParsedOrNull(
            bookId = BookId.RUT,
            kind = CoverKind.BOOK,
        )
        assertNotNull(shown)
        assertSame(shown, parsed)
    }

    private fun TestScope.createStore(): CoverCompositionStore = CoverCompositionStore(
        observeCover = { _, _ -> cover },
        dispatcher = StandardTestDispatcher(testScheduler),
    )

    private suspend fun CoverCompositionStore.observeRuth(): CoverCompositions? = observeRuthOnDevice().compositions

    private suspend fun CoverCompositionStore.observeRuthOnDevice(): DeviceCover = observe(
        bookId = BookId.RUT,
        kind = CoverKind.BOOK,
    ).first()

    private companion object {
        const val CUT_CHARACTERS = 40
    }
}
