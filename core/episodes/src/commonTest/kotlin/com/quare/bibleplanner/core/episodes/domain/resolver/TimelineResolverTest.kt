package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.ActiveElementModel
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineCueModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridCellModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridHighlightModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridRowModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineLineModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineListItemModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelinePartModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class TimelineResolverTest {
    private val resolver = TimelineResolver()
    private val firstScene = scene(
        imageUrl = "lamp",
        fromSeconds = 10.0,
        toSeconds = 20.0,
    )
    private val secondScene = scene(
        imageUrl = "scribe",
        fromSeconds = 20.0,
        toSeconds = 30.0,
    )
    private val title = TimelineElementModel.Title(
        kicker = "Genesis",
        title = "Before we begin",
        reference = null,
        fromSeconds = 10.0,
        toSeconds = 20.0,
    )

    @Test
    fun `GIVEN a scene WHEN less than 0_3 seconds before it starts THEN it is already on at progress 0`() {
        // Given
        val timeline = timeline(scenes = listOf(firstScene))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 9.75,
        )

        // Then
        assertEquals(
            listOf(
                ActiveSceneModel(
                    scene = firstScene,
                    progress = 0.0,
                ),
            ),
            frame.scenes,
        )
    }

    @Test
    fun `GIVEN a scene WHEN more than 0_3 seconds before it starts THEN it is off`() {
        // Given
        val timeline = timeline(scenes = listOf(firstScene))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 9.5,
        )

        // Then
        assertTrue(frame.scenes.isEmpty())
    }

    @Test
    fun `GIVEN a scene WHEN halfway through it THEN its progress is one half`() {
        // Given
        val timeline = timeline(scenes = listOf(firstScene))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 15.0,
        )

        // Then
        assertEquals(0.5, frame.scenes.single().progress)
    }

    @Test
    fun `GIVEN a scene WHEN less than 0_6 seconds after it ends THEN it stays on at progress 1`() {
        // Given
        val timeline = timeline(scenes = listOf(firstScene))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 20.5,
        )

        // Then
        assertEquals(
            listOf(
                ActiveSceneModel(
                    scene = firstScene,
                    progress = 1.0,
                ),
            ),
            frame.scenes,
        )
    }

    @Test
    fun `GIVEN a scene WHEN more than 0_6 seconds after it ends THEN it is off`() {
        // Given
        val timeline = timeline(scenes = listOf(firstScene))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 20.75,
        )

        // Then
        assertTrue(frame.scenes.isEmpty())
    }

    @Test
    fun `GIVEN two scenes in a row WHEN right after the first ends THEN both are on to cross-fade`() {
        // Given
        val timeline = timeline(
            scenes = listOf(
                firstScene,
                secondScene,
            ),
        )

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 20.25,
        )

        // Then
        assertEquals(
            listOf(
                firstScene,
                secondScene,
            ),
            frame.scenes.map(ActiveSceneModel::scene),
        )
    }

    @Test
    fun `GIVEN a scene that lasts until the end WHEN long after it starts THEN it is on at progress 0`() {
        // Given
        val lastScene = scene(
            imageUrl = "path",
            fromSeconds = 10.0,
            toSeconds = Double.POSITIVE_INFINITY,
        )
        val timeline = timeline(scenes = listOf(lastScene))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 500.0,
        )

        // Then
        assertEquals(
            listOf(
                ActiveSceneModel(
                    scene = lastScene,
                    progress = 0.0,
                ),
            ),
            frame.scenes,
        )
    }

    @Test
    fun `GIVEN an element WHEN at its start THEN it is on with no parts`() {
        // Given
        val timeline = timeline(elements = listOf(title))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 10.0,
        )

        // Then
        assertEquals(
            listOf(
                ActiveElementModel(
                    element = title,
                    visibleParts = 0,
                    highlightedColumns = emptySet(),
                ),
            ),
            frame.elements,
        )
    }

    @Test
    fun `GIVEN an element WHEN at its end THEN it is off`() {
        // Given
        val timeline = timeline(elements = listOf(title))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 20.0,
        )

        // Then
        assertTrue(frame.elements.isEmpty())
    }

    @Test
    fun `GIVEN an element WHEN just before its start THEN it is off`() {
        // Given
        val timeline = timeline(elements = listOf(title))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 9.99,
        )

        // Then
        assertTrue(frame.elements.isEmpty())
    }

    @Test
    fun `GIVEN an end card that lasts until the end WHEN long after it starts THEN it is on`() {
        // Given
        val endCard = TimelineElementModel.EndCard(
            title = "Next: In the beginning",
            subtitle = null,
            fromSeconds = 10.0,
            toSeconds = Double.POSITIVE_INFINITY,
        )
        val timeline = timeline(elements = listOf(endCard))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 10_000.0,
        )

        // Then
        assertEquals(
            listOf(endCard),
            frame.elements.map(ActiveElementModel::element),
        )
    }

    @Test
    fun `GIVEN a list WHEN between two item anchors THEN shows the items whose anchor has passed`() {
        // Given
        val timeline = timeline(elements = listOf(itemList()))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 13.0,
        )

        // Then
        assertEquals(2, frame.elements.single().visibleParts)
    }

    @Test
    fun `GIVEN a list with an item without an anchor WHEN the list starts THEN that item shows with it`() {
        // Given
        val timeline = timeline(elements = listOf(itemList()))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 10.0,
        )

        // Then
        assertEquals(1, frame.elements.single().visibleParts)
    }

    @Test
    fun `GIVEN a grid WHEN inside the first highlight THEN shows the first row and highlights its column`() {
        // Given
        val timeline = timeline(elements = listOf(grid()))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 14.5,
        )

        // Then
        val active = frame.elements.single()
        assertEquals(1, active.visibleParts)
        assertEquals(setOf(0), active.highlightedColumns)
    }

    @Test
    fun `GIVEN a grid WHEN one highlight ends and the next begins THEN shows both rows and the next column`() {
        // Given
        val timeline = timeline(elements = listOf(grid()))

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 15.0,
        )

        // Then
        val active = frame.elements.single()
        assertEquals(2, active.visibleParts)
        assertEquals(setOf(2), active.highlightedColumns)
    }

    @Test
    fun `GIVEN two cues WHEN the second starts while the first lingers THEN shows the second`() {
        // Given
        val timeline = timeline(cues = cues())

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 5.0,
        )

        // Then
        assertEquals("second", frame.cue?.text)
    }

    @Test
    fun `GIVEN a cue WHEN less than 0_25 seconds after its end THEN it is still shown`() {
        // Given
        val timeline = timeline(cues = cues())

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 8.125,
        )

        // Then
        assertEquals("second", frame.cue?.text)
    }

    @Test
    fun `GIVEN a cue WHEN more than 0_25 seconds after its end THEN no cue is shown`() {
        // Given
        val timeline = timeline(cues = cues())

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 8.5,
        )

        // Then
        assertNull(frame.cue)
    }

    @Test
    fun `GIVEN two cues WHEN finding the cue in the middle of the second THEN it is the second`() {
        // Given
        val timeline = timeline(cues = cues())

        // When
        val cue = resolver.findCueAt(
            timeline = timeline,
            seconds = 6.5,
        )

        // Then
        assertEquals("second", cue?.text)
    }

    @Test
    fun `GIVEN cues WHEN finding the cue before the first one starts THEN there is none`() {
        // Given
        val timeline = timeline(cues = cues().drop(1))

        // When
        val cue = resolver.findCueAt(
            timeline = timeline,
            seconds = 4.5,
        )

        // Then
        assertNull(cue)
    }

    @Test
    fun `GIVEN cues WHEN finding the cue long after the last one ends THEN there is none`() {
        // Given
        val timeline = timeline(cues = cues())

        // When
        val cue = resolver.findCueAt(
            timeline = timeline,
            seconds = 60.0,
        )

        // Then
        assertNull(cue)
    }

    @Test
    fun `GIVEN a line WHEN less than 0_3 seconds after it ends THEN its speaker is still speaking`() {
        // Given
        val timeline = timeline(lines = lines())

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 10.25,
        )

        // Then
        assertEquals("guide", frame.speakerId)
    }

    @Test
    fun `GIVEN a line WHEN less than 0_15 seconds before it starts THEN its speaker is already speaking`() {
        // Given
        val timeline = timeline(lines = lines())

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 11.875,
        )

        // Then
        assertEquals("curious", frame.speakerId)
    }

    @Test
    fun `GIVEN a pause between lines WHEN in the middle of it THEN nobody speaks but the line is the previous one`() {
        // Given
        val timeline = timeline(lines = lines())

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 11.0,
        )

        // Then
        assertNull(frame.speakerId)
        assertEquals(1, frame.lineNumber)
    }

    @Test
    fun `GIVEN two overlapping lines WHEN both are speaking THEN the speaker is the one of the later line`() {
        // Given
        val timeline = timeline(lines = lines())

        // When
        val frame = resolver.getFrameAt(
            timeline = timeline,
            seconds = 19.75,
        )

        // Then
        assertEquals("guide", frame.speakerId)
    }

    @Test
    fun `GIVEN a pause after a line WHEN asking the line at that time THEN returns the line before the pause`() {
        // Given
        val timeline = timeline(lines = lines())

        // When
        val line = resolver.findLineAt(
            timeline = timeline,
            seconds = 11.0,
        )

        // Then
        assertEquals(1, line?.number)
    }

    @Test
    fun `GIVEN a time before the first line WHEN asking the line at that time THEN there is none`() {
        // Given
        val timeline = timeline(
            lines = listOf(
                line(
                    number = 1,
                    speakerId = "guide",
                    startSeconds = 1.0,
                    endSeconds = 5.0,
                ),
            ),
        )

        // When
        val line = resolver.findLineAt(
            timeline = timeline,
            seconds = 0.5,
        )

        // Then
        assertNull(line)
    }

    @Test
    fun `GIVEN a line number WHEN asking where it starts THEN returns its start`() {
        // Given
        val timeline = timeline(lines = lines())

        // When
        val start = resolver.startOfLine(
            timeline = timeline,
            lineNumber = 2,
        )

        // Then
        assertEquals(12.0, start)
    }

    @Test
    fun `GIVEN a line number the timeline does not have WHEN asking where it starts THEN there is no start`() {
        // Given
        val timeline = timeline(lines = lines())

        // When
        val start = resolver.startOfLine(
            timeline = timeline,
            lineNumber = 9,
        )

        // Then
        assertNull(start)
    }

    @Test
    fun `GIVEN a timeline without parts WHEN finding the part playing THEN there is none`() {
        // Given
        val timeline = timeline()
        val seconds = 5.0

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertNull(index)
    }

    @Test
    fun `GIVEN parts WHEN finding the part playing before the first one starts THEN there is none`() {
        // Given
        val timeline = timeline(parts = parts())
        val seconds = 4.99

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertNull(index)
    }

    @Test
    fun `GIVEN parts WHEN finding the part playing exactly at the start of the first THEN it is the first`() {
        // Given
        val timeline = timeline(parts = parts())
        val seconds = 5.0

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertEquals(0, index)
    }

    @Test
    fun `GIVEN parts WHEN finding the part playing in the middle of the second THEN it is the second`() {
        // Given
        val timeline = timeline(parts = parts())
        val seconds = 42.0

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertEquals(1, index)
    }

    @Test
    fun `GIVEN a seek to the second part WHEN it lands a millisecond short THEN it is the second`() {
        // Given
        val timeline = timeline(parts = parts())
        val seconds = 29.999

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertEquals(1, index)
    }

    @Test
    fun `GIVEN parts WHEN finding the part playing exactly at the start of the second THEN it is the second`() {
        // Given
        val timeline = timeline(parts = parts())
        val seconds = 30.0

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertEquals(1, index)
    }

    @Test
    fun `GIVEN parts WHEN finding the part playing just before the second starts THEN it is still the first`() {
        // Given
        val timeline = timeline(parts = parts())
        val seconds = 29.99

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertEquals(0, index)
    }

    @Test
    fun `GIVEN parts WHEN finding the part playing after the last one starts THEN it is the last until the end`() {
        // Given
        val timeline = timeline(parts = parts())
        val seconds = 10000.0

        // When
        val index = resolver.findPartIndexAt(
            timeline = timeline,
            seconds = seconds,
        )

        // Then
        assertEquals(2, index)
    }

    private fun itemList(): TimelineElementModel.ItemList = TimelineElementModel.ItemList(
        heading = "Torah",
        items = listOf(
            TimelineListItemModel(
                text = "Genesis",
                caption = null,
                appearsAtSeconds = 10.0,
            ),
            TimelineListItemModel(
                text = "Exodus",
                caption = null,
                appearsAtSeconds = 12.0,
            ),
            TimelineListItemModel(
                text = "Leviticus",
                caption = null,
                appearsAtSeconds = 14.0,
            ),
        ),
        fromSeconds = 10.0,
        toSeconds = 20.0,
    )

    private fun grid(): TimelineElementModel.Grid = TimelineElementModel.Grid(
        rows = listOf(
            gridRow(
                label = "Genesis",
                appearsAtSeconds = 10.0,
            ),
            gridRow(
                label = "Exodus",
                appearsAtSeconds = 15.0,
            ),
        ),
        highlights = listOf(
            TimelineGridHighlightModel(
                column = 0,
                fromSeconds = 12.0,
                toSeconds = 15.0,
            ),
            TimelineGridHighlightModel(
                column = 2,
                fromSeconds = 15.0,
                toSeconds = 20.0,
            ),
        ),
        fromSeconds = 10.0,
        toSeconds = 20.0,
    )

    private fun gridRow(
        label: String,
        appearsAtSeconds: Double,
    ): TimelineGridRowModel = TimelineGridRowModel(
        label = label,
        appearsAtSeconds = appearsAtSeconds,
        cells = listOf(
            TimelineGridCellModel(
                kicker = null,
                text = "Origins",
            ),
        ),
    )

    private fun cues(): List<TimelineCueModel> = listOf(
        TimelineCueModel(
            startSeconds = 0.0,
            endSeconds = 5.0,
            text = "first",
            speakerId = "guide",
        ),
        TimelineCueModel(
            startSeconds = 5.0,
            endSeconds = 8.0,
            text = "second",
            speakerId = "guide",
        ),
    )

    private fun lines(): List<TimelineLineModel> = listOf(
        line(
            number = 1,
            speakerId = "guide",
            startSeconds = 0.0,
            endSeconds = 10.0,
        ),
        line(
            number = 2,
            speakerId = "curious",
            startSeconds = 12.0,
            endSeconds = 20.0,
        ),
        line(
            number = 3,
            speakerId = "guide",
            startSeconds = 19.5,
            endSeconds = 25.0,
        ),
    )

    private fun line(
        number: Int,
        speakerId: String,
        startSeconds: Double,
        endSeconds: Double,
    ): TimelineLineModel = TimelineLineModel(
        number = number,
        speakerId = speakerId,
        startSeconds = startSeconds,
        endSeconds = endSeconds,
        text = "Line $number",
    )

    private fun scene(
        imageUrl: String,
        fromSeconds: Double,
        toSeconds: Double,
    ): TimelineSceneModel = TimelineSceneModel(
        imageUrl = imageUrl,
        imageCacheKey = imageUrl,
        motion = SceneMotionModel.ZOOM_IN,
        fromSeconds = fromSeconds,
        toSeconds = toSeconds,
    )

    private fun parts(): List<TimelinePartModel> = listOf(
        TimelinePartModel(
            title = "A night without any light",
            lineNumber = 2,
            startSeconds = 5.0,
        ),
        TimelinePartModel(
            title = "Who wrote it",
            lineNumber = 6,
            startSeconds = 30.0,
        ),
        TimelinePartModel(
            title = "What comes next",
            lineNumber = 11,
            startSeconds = 60.0,
        ),
    )

    private fun timeline(
        lines: List<TimelineLineModel> = emptyList(),
        cues: List<TimelineCueModel> = emptyList(),
        scenes: List<TimelineSceneModel> = emptyList(),
        elements: List<TimelineElementModel> = emptyList(),
        parts: List<TimelinePartModel> = emptyList(),
    ): EpisodeTimelineModel = EpisodeTimelineModel(
        title = "Before we begin",
        speakers = mapOf("guide" to "Diego"),
        lines = lines,
        cues = cues,
        scenes = scenes,
        elements = elements,
        parts = parts,
    )
}
