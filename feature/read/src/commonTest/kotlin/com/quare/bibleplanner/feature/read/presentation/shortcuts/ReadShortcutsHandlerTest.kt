package com.quare.bibleplanner.feature.read.presentation.shortcuts

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.feature.read.domain.model.ReaderFocusAid
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.model.ReaderMoreOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadShortcutsHandlerTest {
    private lateinit var handler: ReadShortcutsHandler
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private lateinit var focusAidWrites: List<ReaderFocusAid>
    private lateinit var verticalReadingWrites: List<Boolean>
    private lateinit var rulerLinesWrites: List<Int>

    @Test
    fun `GIVEN the menu WHEN selecting the appearance THEN opens it and tracks the menu as its source`() = runTest {
        // Given
        prepareScenario()

        // When
        handler.select(ReaderMoreOption.APPEARANCE)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Navigate(ReaderAppearanceNavRoute)),
            actual = commands,
        )
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "reader_more_option_selected" to mapOf("option" to "appearance"),
                "reader_appearance_opened" to mapOf("source" to "more_options"),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the menu WHEN selecting annotations THEN opens them or goes back to the ones under the chapter`() =
        runTest {
            // Given
            prepareScenario()

            // When
            handler.select(ReaderMoreOption.ANNOTATIONS)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(NavigationCommand.NavigateOrPopTo(AnnotationsNavRoute)),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the menu WHEN selecting annotations THEN tracks only the selection and writes no setting`() = runTest {
        // Given
        prepareScenario(
            isVerticalReadingEnabled = true,
            isRulerEnabled = true,
        )

        // When
        handler.select(ReaderMoreOption.ANNOTATIONS)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "reader_more_option_selected" to mapOf("option" to "annotations"),
            ),
            actual = trackedEvents,
        )
        assertEquals(
            expected = emptyList(),
            actual = focusAidWrites,
        )
        assertEquals(
            expected = emptyList(),
            actual = verticalReadingWrites,
        )
    }

    @Test
    fun `GIVEN the menu WHEN selecting Bible versions THEN opens the Bible version selector`() = runTest {
        // Given
        prepareScenario()

        // When
        handler.select(ReaderMoreOption.BIBLE_VERSIONS)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Navigate(BibleVersionSelectorRoute)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN the menu WHEN selecting Bible versions THEN tracks it as a manage click and writes no setting`() =
        runTest {
            // Given
            prepareScenario(
                isVerticalReadingEnabled = true,
                isRulerEnabled = true,
            )

            // When
            handler.select(ReaderMoreOption.BIBLE_VERSIONS)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Pair<String, Map<String, Any>>>(
                    "reader_more_option_selected" to mapOf("option" to "bible_versions"),
                    "bible_version_manage_clicked" to mapOf("source" to "more_options"),
                ),
                actual = trackedEvents,
            )
            assertEquals(
                expected = emptyList(),
                actual = focusAidWrites,
            )
            assertEquals(
                expected = emptyList(),
                actual = verticalReadingWrites,
            )
        }

    @Test
    fun `GIVEN vertical reading off WHEN selecting vertical reading THEN turns it on and nothing else`() = runTest {
        // Given
        prepareScenario(isVerticalReadingEnabled = false)

        // When
        handler.select(ReaderMoreOption.VERTICAL_READING)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(true),
            actual = verticalReadingWrites,
        )
        assertEquals(
            expected = emptyList(),
            actual = focusAidWrites,
        )
        assertEquals(
            expected = emptyList(),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN vertical reading on WHEN selecting vertical reading THEN turns it off`() = runTest {
        // Given
        prepareScenario(isVerticalReadingEnabled = true)

        // When
        handler.select(ReaderMoreOption.VERTICAL_READING)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(false),
            actual = verticalReadingWrites,
        )
    }

    @Test
    fun `GIVEN vertical reading off WHEN selecting vertical reading THEN tracks the selection and the toggle on`() =
        runTest {
            // Given
            prepareScenario(isVerticalReadingEnabled = false)

            // When
            handler.select(ReaderMoreOption.VERTICAL_READING)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Pair<String, Map<String, Any>>>(
                    "reader_more_option_selected" to mapOf("option" to "vertical_reading"),
                    "reader_vertical_reading_toggled" to mapOf(
                        "is_enabled" to true,
                        "source" to "more_options",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN vertical reading on WHEN selecting vertical reading THEN tracks the selection and the toggle off`() =
        runTest {
            // Given
            prepareScenario(isVerticalReadingEnabled = true)

            // When
            handler.select(ReaderMoreOption.VERTICAL_READING)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Pair<String, Map<String, Any>>>(
                    "reader_more_option_selected" to mapOf("option" to "vertical_reading"),
                    "reader_vertical_reading_toggled" to mapOf(
                        "is_enabled" to false,
                        "source" to "more_options",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN vertical reading turned on from the menu WHEN selecting it again THEN turns it off`() = runTest {
        // Given
        prepareScenario(isVerticalReadingEnabled = false)
        handler.select(ReaderMoreOption.VERTICAL_READING)

        // When
        handler.select(ReaderMoreOption.VERTICAL_READING)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                true,
                false,
            ),
            actual = verticalReadingWrites,
        )
        assertEquals(
            expected = listOf<Map<String, Any>>(
                mapOf(
                    "is_enabled" to true,
                    "source" to "more_options",
                ),
                mapOf(
                    "is_enabled" to false,
                    "source" to "more_options",
                ),
            ),
            actual = trackedParamsOf("reader_vertical_reading_toggled"),
        )
    }

    @Test
    fun `GIVEN the ruler off WHEN selecting the reading ruler THEN sets the ruler focus aid and nothing else`() =
        runTest {
            // Given
            prepareScenario(isRulerEnabled = false)

            // When
            handler.select(ReaderMoreOption.READING_RULER)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(ReaderFocusAid.RULER),
                actual = focusAidWrites,
            )
            assertEquals(
                expected = emptyList(),
                actual = verticalReadingWrites,
            )
            assertEquals(
                expected = emptyList(),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the ruler on WHEN selecting the reading ruler THEN turns the ruler off`() = runTest {
        // Given
        prepareScenario(isRulerEnabled = true)

        // When
        handler.select(ReaderMoreOption.READING_RULER)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(ReaderFocusAid.NONE),
            actual = focusAidWrites,
        )
    }

    @Test
    fun `GIVEN the ruler off WHEN selecting the reading ruler THEN tracks the selection and the ruler focus aid`() =
        runTest {
            // Given
            prepareScenario(isRulerEnabled = false)

            // When
            handler.select(ReaderMoreOption.READING_RULER)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Pair<String, Map<String, Any>>>(
                    "reader_more_option_selected" to mapOf("option" to "reading_ruler"),
                    "reader_focus_aid_changed" to mapOf(
                        "focus_aid" to "ruler",
                        "source" to "more_options",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the ruler on WHEN selecting the reading ruler THEN tracks the selection and no focus aid`() = runTest {
        // Given
        prepareScenario(isRulerEnabled = true)

        // When
        handler.select(ReaderMoreOption.READING_RULER)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "reader_more_option_selected" to mapOf("option" to "reading_ruler"),
                "reader_focus_aid_changed" to mapOf(
                    "focus_aid" to "none",
                    "source" to "more_options",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the ruler turned on from the menu WHEN selecting it again THEN turns it off`() = runTest {
        // Given
        prepareScenario(isRulerEnabled = false)
        handler.select(ReaderMoreOption.READING_RULER)

        // When
        handler.select(ReaderMoreOption.READING_RULER)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                ReaderFocusAid.RULER,
                ReaderFocusAid.NONE,
            ),
            actual = focusAidWrites,
        )
        assertEquals(
            expected = listOf<Map<String, Any>>(
                mapOf(
                    "focus_aid" to "ruler",
                    "source" to "more_options",
                ),
                mapOf(
                    "focus_aid" to "none",
                    "source" to "more_options",
                ),
            ),
            actual = trackedParamsOf("reader_focus_aid_changed"),
        )
    }

    @Test
    fun `GIVEN the ruler on WHEN dismissing it from its band THEN turns the ruler off with the ruler as source`() =
        runTest {
            // Given
            prepareScenario(isRulerEnabled = true)

            // When
            handler.dismissRuler()
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(ReaderFocusAid.NONE),
                actual = focusAidWrites,
            )
            assertEquals(
                expected = listOf<Pair<String, Map<String, Any>>>(
                    "reader_focus_aid_changed" to mapOf(
                        "focus_aid" to "none",
                        "source" to "ruler",
                    ),
                ),
                actual = trackedEvents,
            )
            assertEquals(
                expected = emptyList(),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the ruler already off WHEN dismissing it from its band THEN still writes the ruler off`() = runTest {
        // Given
        prepareScenario(isRulerEnabled = false)

        // When
        handler.dismissRuler()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(ReaderFocusAid.NONE),
            actual = focusAidWrites,
        )
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "reader_focus_aid_changed" to mapOf(
                    "focus_aid" to "none",
                    "source" to "ruler",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a three line band WHEN stepping it up THEN saves four lines with the ruler as source`() = runTest {
        // Given
        prepareScenario(isRulerEnabled = true)

        // When
        handler.stepRulerLines(1)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(4),
            actual = rulerLinesWrites,
        )
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "reader_ruler_height_changed" to mapOf(
                    "line_count" to 4,
                    "source" to "ruler",
                ),
            ),
            actual = trackedEvents,
        )
        assertEquals(
            expected = emptyList(),
            actual = focusAidWrites,
        )
    }

    @Test
    fun `GIVEN a three line band WHEN stepping it down twice in a row THEN each step counts from the saved height`() =
        runTest {
            // Given
            prepareScenario(isRulerEnabled = true)

            // When
            launch { handler.stepRulerLines(-1) }
            launch { handler.stepRulerLines(-1) }
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Map<String, Any>>(
                    mapOf(
                        "line_count" to 2,
                        "source" to "ruler",
                    ),
                    mapOf(
                        "line_count" to 1,
                        "source" to "ruler",
                    ),
                ),
                actual = trackedParamsOf("reader_ruler_height_changed"),
            )
        }

    @Test
    fun `GIVEN the tallest band WHEN stepping it up THEN keeps four lines and tracks nothing`() = runTest {
        // Given
        prepareScenario(
            isRulerEnabled = true,
            rulerLines = 4,
        )

        // When
        handler.stepRulerLines(1)
        runCurrent()

        // Then
        assertEquals(
            expected = 4,
            actual = rulerLinesWrites.last(),
        )
        assertEquals(
            expected = emptyList(),
            actual = trackedEvents,
        )
    }

    private fun trackedParamsOf(eventName: String): List<Map<String, Any>> = trackedEvents
        .filter { (name, _) -> name == eventName }
        .map { (_, params) -> params }

    private fun TestScope.prepareScenario(
        isVerticalReadingEnabled: Boolean = false,
        isRulerEnabled: Boolean = false,
        rulerLines: Int = 3,
    ) {
        val navigator = Navigator()
        val currentSettings = MutableStateFlow(
            ReaderSettingsModel(
                fontSizeSp = 18f,
                font = ReaderFont.LORA,
                isRulerEnabled = isRulerEnabled,
                rulerLines = rulerLines,
                isFocusedVerseEnabled = false,
                isVerticalReadingEnabled = isVerticalReadingEnabled,
                isNoteIconEnabled = true,
            ),
        )
        val collectedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = collectedEvents
        val collectedFocusAids = mutableListOf<ReaderFocusAid>()
        focusAidWrites = collectedFocusAids
        val collectedVerticalReading = mutableListOf<Boolean>()
        verticalReadingWrites = collectedVerticalReading
        val collectedRulerLines = mutableListOf<Int>()
        rulerLinesWrites = collectedRulerLines
        handler = ReadShortcutsHandler(
            navigator = navigator,
            observeReaderSettings = { currentSettings },
            setReaderFocusAid = { focusAid ->
                collectedFocusAids += focusAid
                currentSettings.update { it.copy(isRulerEnabled = focusAid == ReaderFocusAid.RULER) }
            },
            setReaderRulerLines = { lines ->
                val savedLines = lines.coerceIn(
                    minimumValue = 1,
                    maximumValue = 4,
                )
                collectedRulerLines += savedLines
                currentSettings.update { it.copy(rulerLines = savedLines) }
                savedLines
            },
            setReaderVerticalReading = { isEnabled ->
                collectedVerticalReading += isEnabled
                currentSettings.update { it.copy(isVerticalReadingEnabled = isEnabled) }
            },
            trackEvent = { name, params -> collectedEvents += name to params },
        )
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
    }
}
