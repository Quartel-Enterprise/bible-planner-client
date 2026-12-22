package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.navigation.root.scene.StudyPanelScene
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.getChapterStudyPane
import com.quare.bibleplanner.core.model.route.getReaderPane
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

internal class StudyPanelSceneStrategyTest {
    private val dayRoute = DayNavRoute(
        dayNumber = 1,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val homeEntry = entry(key = MainNavRoute)
    private val readerEntry = entry(
        key = ReadNavRoute(
            bookId = "GEN",
            chapterNumber = 1,
            isChapterRead = false,
            isFromBookDetails = false,
            targetVerseNumbers = emptyList(),
        ),
        metadata = getReaderPane(),
    )
    private val chapterStudyEntry = entry(
        key = ChapterStudyNavRoute(
            bookId = "GEN",
            chapterNumber = 1,
            isCompanion = false,
        ),
        metadata = getChapterStudyPane(),
    )

    private lateinit var strategy: StudyPanelSceneStrategy

    @Test
    fun `GIVEN a wide window with a chapter study over the reader WHEN calculating THEN shows them side by side`() {
        // Given
        prepareScenario(isStudyPaneShown = true)

        // When
        val scene = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))

        // Then
        assertIs<StudyPanelScene>(scene)
        assertEquals(readerEntry.contentKey, scene.key)
        assertEquals(listOf(readerEntry, chapterStudyEntry), scene.entries)
        assertEquals(listOf(homeEntry), scene.previousEntries)
    }

    @Test
    fun `GIVEN a narrow window with a chapter study over the reader WHEN calculating THEN has no panel`() {
        // Given
        prepareScenario(isStudyPaneShown = false)

        // When
        val scene = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))

        // Then
        assertNull(scene)
    }

    @Test
    fun `GIVEN a chapter study over a day WHEN calculating THEN has no panel`() {
        // Given
        prepareScenario(isStudyPaneShown = true)

        // When
        val scene = calculate(listOf(homeEntry, entry(key = dayRoute), chapterStudyEntry))

        // Then
        assertNull(scene)
    }

    @Test
    fun `GIVEN a narrow window WHEN calculating THEN leaves the entries to the next strategy`() {
        // Given
        prepareScenario(isStudyPaneShown = false)

        // When
        val scene = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))

        // Then
        assertNull(scene)
    }

    @Test
    fun `GIVEN fewer than two entries WHEN calculating THEN has no panel`() {
        // Given
        prepareScenario(isStudyPaneShown = true)

        // When
        val fromEmpty = calculate(emptyList())
        val fromSingle = calculate(listOf(chapterStudyEntry))

        // Then
        assertNull(fromEmpty)
        assertNull(fromSingle)
    }

    @Test
    fun `GIVEN a top entry that is not the study pane WHEN calculating THEN has no panel`() {
        // Given
        prepareScenario(isStudyPaneShown = true)

        // When
        val scene = calculate(listOf(readerEntry, entry(key = ThemeNavRoute)))

        // Then
        assertNull(scene)
    }

    @Test
    fun `GIVEN a study pane over an entry that is not the reader WHEN calculating THEN has no panel`() {
        // Given
        prepareScenario(isStudyPaneShown = true)

        // When
        val scene = calculate(listOf(homeEntry, chapterStudyEntry))

        // Then
        assertNull(scene)
    }

    @Test
    fun `GIVEN the same entries WHEN calculating twice with other ratios THEN keeps the same scene`() {
        // Given
        prepareScenario(isStudyPaneShown = true)
        val first = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))
        prepareScenario(
            isStudyPaneShown = true,
            readingFraction = 0.7f,
        )

        // When
        val second = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals(first.toString(), second.toString())
    }

    @Test
    fun `GIVEN a resized window WHEN calculating with other limits THEN builds a different scene`() {
        // Given
        prepareScenario(isStudyPaneShown = true)
        val beforeResize = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))
        prepareScenario(
            isStudyPaneShown = true,
            readingFractionRange = 0.3f..0.6f,
        )

        // When
        val afterResize = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))

        // Then
        assertNotEquals(beforeResize, afterResize)
    }

    @Test
    fun `GIVEN different previous entries WHEN calculating THEN builds a different scene`() {
        // Given
        prepareScenario(isStudyPaneShown = true)
        val withHome = calculate(listOf(homeEntry, readerEntry, chapterStudyEntry))

        // When
        val withoutHome = calculate(listOf(readerEntry, chapterStudyEntry))

        // Then
        assertNotEquals(withHome, withoutHome)
        assertNotEquals<Any?>(withHome, readerEntry)
    }

    private fun calculate(entries: List<NavEntry<NavKey>>): Scene<NavKey>? =
        with(strategy) { SceneStrategyScope<NavKey>().calculateScene(entries) }

    private fun entry(
        key: NavKey,
        metadata: Map<String, Any> = emptyMap(),
    ): NavEntry<NavKey> = NavEntry(
        key = key,
        metadata = metadata,
        content = {},
    )

    private fun prepareScenario(
        isStudyPaneShown: Boolean,
        readingFraction: Float = 0.5f,
        readingFractionRange: ClosedFloatingPointRange<Float> = 0f..1f,
    ) {
        strategy = StudyPanelSceneStrategy(
            isStudyPaneShown = isStudyPaneShown,
            readingFraction = readingFraction,
            readingFractionRange = readingFractionRange,
            foldSplit = null,
            onReadingFractionCommit = {},
        )
    }
}
