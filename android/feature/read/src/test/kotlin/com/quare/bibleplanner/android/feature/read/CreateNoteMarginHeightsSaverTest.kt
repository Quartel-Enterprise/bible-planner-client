package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class CreateNoteMarginHeightsSaverTest {
    private lateinit var saved: Map<String, Map<String, Int>>

    @Test
    fun `GIVEN kept heights WHEN restoring them in the same layout THEN brings them back`() {
        // Given
        prepareScenario()

        // When
        val restored = createNoteMarginHeightsSaver(LAYOUT_KEY).restore(saved)

        // Then
        assertEquals(
            expected = ROW_HEIGHT,
            actual = restored?.get(ROW_KEY),
        )
    }

    @Test
    fun `GIVEN kept heights WHEN restoring them in another layout THEN starts without them`() {
        // Given
        prepareScenario()

        // When
        val restored = createNoteMarginHeightsSaver("another layout").restore(saved)

        // Then
        assertNull(restored)
    }

    private fun prepareScenario() {
        val noteMarginHeights = NoteMarginHeights(emptyMap()).apply {
            keep(
                rowKey = ROW_KEY,
                height = ROW_HEIGHT,
            )
        }
        val saverScope = SaverScope { true }
        saved = assertNotNull(with(createNoteMarginHeightsSaver(LAYOUT_KEY)) { saverScope.save(noteMarginHeights) })
    }

    private companion object {
        const val LAYOUT_KEY = "layout"
        const val ROW_KEY = "row"
        const val ROW_HEIGHT = 300
    }
}
