package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.TimelineDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridCellModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridHighlightModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridRowModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineListItemModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelinePartModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class TimelineMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    // Why: decodes the DTO without failing on absent nullable keys, so these tests cover only the mapping.
    private val dtoJson = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
    private val mapper = TimelineMapper(createEpisodesJson(json))

    @Test
    fun `GIVEN the real Genesis introduction WHEN mapping THEN keeps its title speakers lines and cues`() {
        // Given
        val dto = genesisTimeline()

        // When
        val timeline = map(dto)

        // Then
        assertEquals("Antes de começar", timeline.title)
        assertEquals(
            mapOf(
                "guide" to "Diego",
                "curious" to "Laura",
            ),
            timeline.speakers,
        )
        assertEquals(29, timeline.lines.size)
        assertEquals(58, timeline.cues.size)
    }

    @Test
    fun `GIVEN the real Genesis introduction WHEN mapping THEN keeps every element in order`() {
        // Given
        val dto = genesisTimeline()

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(
                TimelineElementModel.Title::class,
                TimelineElementModel.ItemList::class,
                TimelineElementModel.ItemList::class,
                TimelineElementModel.Grid::class,
                TimelineElementModel.Quote::class,
                TimelineElementModel.ItemList::class,
                TimelineElementModel.ItemList::class,
                TimelineElementModel.EndCard::class,
            ),
            timeline.elements.map { element -> element::class },
        )
    }

    @Test
    fun `GIVEN a title anchored at a fraction of a line WHEN mapping THEN resolves it to that point of the line`() {
        // Given
        val dto = genesisTimeline()

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            TimelineElementModel.Title(
                kicker = "Gênesis · Episódio 0",
                title = "Antes de começar",
                reference = "Uma introdução ao livro",
                fromSeconds = 20.18 + (29.839 - 20.18) * 0.15,
                toSeconds = 30.37,
            ),
            timeline.elements.first(),
        )
    }

    @Test
    fun `GIVEN an end card until the end WHEN mapping THEN it lasts forever`() {
        // Given
        val dto = genesisTimeline()

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            TimelineElementModel.EndCard(
                title = "Próximo: No princípio",
                subtitle = "Episódio 1 · Gênesis 1–2",
                fromSeconds = 216.45 + (223.774 - 216.45) * 0.55,
                toSeconds = Double.POSITIVE_INFINITY,
            ),
            timeline.elements.last(),
        )
    }

    @Test
    fun `GIVEN the real Genesis grid WHEN mapping THEN resolves its row and its highlighted columns`() {
        // Given
        val dto = genesisTimeline()

        // When
        val timeline = map(dto)

        // Then
        val grid = assertIs<TimelineElementModel.Grid>(timeline.elements[3])
        val rowStart = 107.46 + (111.705 - 107.46) * 0.5
        assertEquals(rowStart, grid.fromSeconds)
        assertEquals(164.59, grid.toSeconds)
        assertEquals(
            listOf(
                TimelineGridRowModel(
                    label = "Gênesis",
                    appearsAtSeconds = rowStart,
                    cells = listOf(
                        TimelineGridCellModel(
                            kicker = "Caps. 1–11",
                            text = "As origens",
                        ),
                        TimelineGridCellModel(
                            kicker = "Caps. 12–36",
                            text = "Os patriarcas",
                        ),
                        TimelineGridCellModel(
                            kicker = "Caps. 37–50",
                            text = "José",
                        ),
                    ),
                ),
            ),
            grid.rows,
        )
        assertEquals(
            listOf(
                TimelineGridHighlightModel(
                    column = 0,
                    fromSeconds = 112.25,
                    toSeconds = 123.23,
                ),
                TimelineGridHighlightModel(
                    column = 1,
                    fromSeconds = 125.179,
                    toSeconds = 144.82 + (159.208 - 144.82) * 0.4,
                ),
                TimelineGridHighlightModel(
                    column = 2,
                    fromSeconds = 144.82 + (159.208 - 144.82) * 0.4,
                    toSeconds = 164.59,
                ),
            ),
            grid.highlights,
        )
    }

    @Test
    fun `GIVEN the real Genesis scenes WHEN mapping THEN builds each image URL and reads each motion`() {
        // Given
        val dto = genesisTimeline()

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(
                "image:lamp" to SceneMotionModel.ZOOM_IN,
                "image:scribe" to SceneMotionModel.ZOOM_OUT,
                "image:exodus" to SceneMotionModel.PAN,
                "image:origins" to SceneMotionModel.ZOOM_IN,
                "image:tents" to SceneMotionModel.ZOOM_OUT,
                "image:egypt" to SceneMotionModel.PAN,
                "image:path" to SceneMotionModel.ZOOM_IN,
            ),
            timeline.scenes.map { scene -> scene.imageUrl to scene.motion },
        )
        assertEquals(
            TimelineSceneModel(
                imageUrl = "image:path",
                imageCacheKey = "image:path",
                motion = SceneMotionModel.ZOOM_IN,
                fromSeconds = 180.007,
                toSeconds = 225.105,
            ),
            timeline.scenes.last(),
        )
    }

    @Test
    fun `GIVEN a list with an item without an anchor WHEN mapping THEN that item appears with the list`() {
        // Given
        val dto = timeline(
            elements = """{"type": "list", "items": [{"text": "Genesis"}, """ +
                """{"text": "Exodus", "caption": "out", "at": {"line": 2, "at": 0.5}}], """ +
                """"from": {"line": 1, "at": 0.5}, "to": {"line": 3}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            TimelineElementModel.ItemList(
                heading = null,
                items = listOf(
                    TimelineListItemModel(
                        text = "Genesis",
                        caption = null,
                        appearsAtSeconds = 5.0,
                    ),
                    TimelineListItemModel(
                        text = "Exodus",
                        caption = "out",
                        appearsAtSeconds = 15.0,
                    ),
                ),
                fromSeconds = 5.0,
                toSeconds = 20.0,
            ),
            timeline.elements.single(),
        )
    }

    @Test
    fun `GIVEN a grid row without an anchor WHEN mapping THEN the row appears with the grid`() {
        // Given
        val dto = timeline(
            elements = """{"type": "grid", "rows": [{"cells": [{"text": "Origins"}]}], """ +
                """"from": {"line": 2}, "to": "end"}""",
        )

        // When
        val timeline = map(dto)

        // Then
        val grid = assertIs<TimelineElementModel.Grid>(timeline.elements.single())
        assertEquals(10.0, grid.rows.single().appearsAtSeconds)
        assertEquals(emptyList(), grid.highlights)
    }

    @Test
    fun `GIVEN an element of a type the app does not know WHEN mapping THEN skips only that element`() {
        // Given
        val dto = timeline(
            elements = """{"type": "video", "src": "x.mp4", "from": {"line": 1}, "to": {"line": 2}}, """ +
                """{"type": "quote", "text": "In the beginning", "from": {"line": 1}, "to": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(
                TimelineElementModel.Quote(
                    text = "In the beginning",
                    reference = null,
                    fromSeconds = 0.0,
                    toSeconds = 10.0,
                ),
            ),
            timeline.elements,
        )
    }

    @Test
    fun `GIVEN a quote that comes with its quotation marks WHEN mapping THEN leaves them to the app`() {
        // Given
        val dto = timeline(
            elements = """{"type": "quote", "text": "“In the beginning”", "from": {"line": 1}, "to": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        val quote = assertIs<TimelineElementModel.Quote>(timeline.elements.single())
        assertEquals("In the beginning", quote.text)
    }

    @Test
    fun `GIVEN an element pointing at a missing line WHEN mapping THEN skips only that element`() {
        // Given
        val dto = timeline(
            elements = """{"type": "quote", "text": "Lost", "from": {"line": 99}, "to": {"line": 2}}, """ +
                """{"type": "quote", "text": "Ends lost", "from": {"line": 1}, "to": {"line": 99}}, """ +
                """{"type": "endCard", "title": "Next", "from": {"line": 3}, "to": "end"}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(
                TimelineElementModel.EndCard(
                    title = "Next",
                    subtitle = null,
                    fromSeconds = 20.0,
                    toSeconds = Double.POSITIVE_INFINITY,
                ),
            ),
            timeline.elements,
        )
    }

    @Test
    fun `GIVEN an element with an anchor that is not a line nor the end WHEN mapping THEN skips that element`() {
        // Given
        val dto = timeline(
            elements = """{"type": "quote", "text": "Odd", "from": "start", "to": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertTrue(timeline.elements.isEmpty())
    }

    @Test
    fun `GIVEN an element missing a required field WHEN mapping THEN skips that element`() {
        // Given
        val dto = timeline(
            elements = """{"type": "title", "kicker": "Genesis", "from": {"line": 1}, "to": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertTrue(timeline.elements.isEmpty())
    }

    @Test
    fun `GIVEN a grid highlight pointing at a missing line WHEN mapping THEN keeps the grid without that highlight`() {
        // Given
        val dto = timeline(
            elements = """{"type": "grid", "rows": [], "highlights": [""" +
                """{"col": 0, "from": {"line": 1}, "to": {"line": 99}}, """ +
                """{"col": 1, "from": {"line": 2}, "to": {"line": 3}}], """ +
                """"from": {"line": 1}, "to": {"line": 3}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        val grid = assertIs<TimelineElementModel.Grid>(timeline.elements.single())
        assertEquals(
            listOf(
                TimelineGridHighlightModel(
                    column = 1,
                    fromSeconds = 10.0,
                    toSeconds = 20.0,
                ),
            ),
            grid.highlights,
        )
    }

    @Test
    fun `GIVEN a scene pointing at a missing line WHEN mapping THEN skips only that scene`() {
        // Given
        val dto = timeline(
            scenes = """{"image": "lost", "motion": "in", "from": {"line": 1}, "to": {"line": 99}}, """ +
                """{"image": "lamp", "motion": "spin", "from": {"line": 2, "at": 0.25}, "to": "end"}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(
                TimelineSceneModel(
                    imageUrl = "image:lamp",
                    imageCacheKey = "image:lamp",
                    motion = SceneMotionModel.ZOOM_IN,
                    fromSeconds = 12.5,
                    toSeconds = 40.0,
                ),
            ),
            timeline.scenes,
        )
    }

    @Test
    fun `GIVEN a grid row anchored to a missing line WHEN mapping THEN drops only that row`() {
        // Given
        val dto = timeline(
            elements = """{"type": "grid", "rows": [{"label": "kept", "cells": [{"text": "Origins"}]}, """ +
                """{"label": "lost", "at": {"line": 40}, "cells": [{"text": "Joseph"}]}], """ +
                """"from": {"line": 2}, "to": "end"}""",
        )

        // When
        val timeline = map(dto)

        // Then
        val grid = assertIs<TimelineElementModel.Grid>(timeline.elements.single())
        assertEquals(listOf("kept"), grid.rows.map { row -> row.label })
    }

    @Test
    fun `GIVEN a list item anchored to a missing line WHEN mapping THEN drops only that item`() {
        // Given
        val dto = timeline(
            elements = """{"type": "list", "items": [{"text": "kept"}, {"text": "lost", "at": {"line": 40}}], """ +
                """"from": {"line": 1}, "to": {"line": 3}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        val list = assertIs<TimelineElementModel.ItemList>(timeline.elements.single())
        assertEquals(listOf("kept"), list.items.map { item -> item.text })
    }

    @Test
    fun `GIVEN a timeline published before parts existed WHEN mapping THEN it has no parts`() {
        // Given
        val dto = genesisTimeline()

        // When
        val timeline = map(dto)

        // Then
        assertEquals(emptyList(), timeline.parts)
    }

    @Test
    fun `GIVEN a timeline without the parts key WHEN mapping THEN it has no parts and keeps its elements`() {
        // Given
        val dto = timeline(
            elements = """{"type": "quote", "text": "In the beginning", "from": {"line": 1}, "to": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(emptyList(), timeline.parts)
        assertEquals(1, timeline.elements.size)
    }

    @Test
    fun `GIVEN parts anchored to lines WHEN mapping THEN each part starts at the start of its line`() {
        // Given
        val dto = timeline(
            parts = """{"title": "Uma noite sem nenhuma luz", "from": {"line": 1}}, """ +
                """{"title": "Quem escreveu", "from": {"line": 2}}, """ +
                """{"title": "O que vem pela frente", "from": {"line": 3}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(
                TimelinePartModel(
                    title = "Uma noite sem nenhuma luz",
                    lineNumber = 1,
                    startSeconds = 0.0,
                ),
                TimelinePartModel(
                    title = "Quem escreveu",
                    lineNumber = 2,
                    startSeconds = 10.0,
                ),
                TimelinePartModel(
                    title = "O que vem pela frente",
                    lineNumber = 3,
                    startSeconds = 20.0,
                ),
            ),
            timeline.parts,
        )
    }

    @Test
    fun `GIVEN the same parts in three languages WHEN mapping THEN each language gets the times of its own lines`() {
        // Given
        val parts = """{"title": "Part one", "from": {"line": 1}}, {"title": "Part two", "from": {"line": 3}}"""
        val dtos = listOf(
            timeline(
                lines = lines(
                    secondStart = 10.0,
                    thirdStart = 20.0,
                ),
                parts = parts,
            ),
            timeline(
                lines = lines(
                    secondStart = 12.5,
                    thirdStart = 27.25,
                ),
                parts = parts,
            ),
            timeline(
                lines = lines(
                    secondStart = 9.0,
                    thirdStart = 18.5,
                ),
                parts = parts,
            ),
        )

        // When
        val starts = dtos.map { dto -> map(dto).parts.map(TimelinePartModel::startSeconds) }

        // Then
        assertEquals(
            listOf(
                listOf(0.0, 20.0),
                listOf(0.0, 27.25),
                listOf(0.0, 18.5),
            ),
            starts,
        )
    }

    @Test
    fun `GIVEN an empty parts list WHEN mapping THEN it has no parts`() {
        // Given
        val dto = timeline(parts = "")

        // When
        val timeline = map(dto)

        // Then
        assertEquals(emptyList(), timeline.parts)
    }

    @Test
    fun `GIVEN a part pointing at a missing line WHEN mapping THEN skips only that part`() {
        // Given
        val dto = timeline(
            parts = """{"title": "First", "from": {"line": 1}}, """ +
                """{"title": "Lost", "from": {"line": 99}}, """ +
                """{"title": "Second", "from": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf("First", "Second"),
            timeline.parts.map(TimelinePartModel::title),
        )
    }

    @Test
    fun `GIVEN a part out of order WHEN mapping THEN skips that part and keeps the later ones in order`() {
        // Given
        val dto = timeline(
            lines = lines(
                secondStart = 10.0,
                thirdStart = 20.0,
                fourthStart = 30.0,
            ),
            parts = """{"title": "First", "from": {"line": 1}}, """ +
                """{"title": "Third", "from": {"line": 3}}, """ +
                """{"title": "Back to two", "from": {"line": 2}}, """ +
                """{"title": "Fourth", "from": {"line": 4}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(1 to "First", 3 to "Third", 4 to "Fourth"),
            timeline.parts.map { part -> part.lineNumber to part.title },
        )
    }

    @Test
    fun `GIVEN two parts on the same line WHEN mapping THEN keeps only the first`() {
        // Given
        val dto = timeline(
            parts = """{"title": "First", "from": {"line": 2}}, """ +
                """{"title": "Again", "from": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf("First"),
            timeline.parts.map(TimelinePartModel::title),
        )
    }

    @Test
    fun `GIVEN a part out of order after a skipped part WHEN mapping THEN orders it against the last kept part`() {
        // Given
        val dto = timeline(
            parts = """{"title": "First", "from": {"line": 1}}, """ +
                """{"title": "Lost", "from": {"line": 99}}, """ +
                """{"title": "Third", "from": {"line": 3}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf("First", "Third"),
            timeline.parts.map(TimelinePartModel::title),
        )
    }

    @Test
    fun `GIVEN unreadable parts WHEN mapping THEN skips each of them and keeps the timeline`() {
        // Given
        val dto = timeline(
            elements = """{"type": "quote", "text": "In the beginning", "from": {"line": 1}, "to": {"line": 2}}""",
            parts = """{"from": {"line": 1}}, """ +
                """{"title": "No anchor"}, """ +
                """{"title": 7, "from": {"line": 1}}, """ +
                """{"title": "Line as text", "from": {"line": "one"}}, """ +
                """{"title": "Until the end", "from": "end"}, """ +
                """{"title": "Odd anchor", "from": "start"}, """ +
                """"Not an object", 3, null, ["A list"], """ +
                """{"title": "Kept", "from": {"line": 2}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf(
                TimelinePartModel(
                    title = "Kept",
                    lineNumber = 2,
                    startSeconds = 10.0,
                ),
            ),
            timeline.parts,
        )
        assertEquals(1, timeline.elements.size)
    }

    @Test
    fun `GIVEN parts that are not a list WHEN mapping THEN it has no parts and keeps the timeline`() {
        // Given
        val dto = timeline(
            elements = """{"type": "quote", "text": "In the beginning", "from": {"line": 1}, "to": {"line": 2}}""",
            partsValue = """{"title": "First", "from": {"line": 1}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(emptyList(), timeline.parts)
        assertEquals(1, timeline.elements.size)
    }

    @Test
    fun `GIVEN a part with a blank title WHEN mapping THEN skips that part`() {
        // Given
        val dto = timeline(
            parts = """{"title": "", "from": {"line": 1}}, """ +
                """{"title": "   ", "from": {"line": 2}}, """ +
                """{"title": "Kept", "from": {"line": 3}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf("Kept"),
            timeline.parts.map(TimelinePartModel::title),
        )
    }

    @Test
    fun `GIVEN a part title with surrounding spaces WHEN mapping THEN trims the title`() {
        // Given
        val dto = timeline(
            parts = """{"title": "  Uma noite sem nenhuma luz \n", "from": {"line": 1}}""",
        )

        // When
        val timeline = map(dto)

        // Then
        assertEquals(
            listOf("Uma noite sem nenhuma luz"),
            timeline.parts.map(TimelinePartModel::title),
        )
    }

    private fun map(dto: TimelineDto): EpisodeTimelineModel = mapper.toModel(
        dto = dto,
        imageUrl = { image -> "image:$image" },
    )

    private fun genesisTimeline(): TimelineDto = dtoJson.decodeFromString(
        TimelineDto.serializer(),
        readFixture("genesis-00-pt-BR-timeline.json"),
    )

    private fun timeline(
        lines: String = lines(
            secondStart = 10.0,
            thirdStart = 20.0,
        ),
        scenes: String = "",
        elements: String = "",
        parts: String? = null,
        // Why: the "parts" value as written, for a file whose "parts" isn't a list at all.
        partsValue: String? = parts?.let { list -> "[$list]" },
    ): TimelineDto = dtoJson.decodeFromString(
        TimelineDto.serializer(),
        """
        {
          "episode": {"title": "Test"},
          "speakers": {"guide": "Diego"},
          "lines": [$lines],
          "cues": [],
          "scenes": [$scenes],
          ${partsValue?.let { value -> "\"parts\": $value," }.orEmpty()}
          "elements": [$elements]
        }
        """.trimIndent(),
    )

    // Why: the same three (or four) script lines, timed as another language's audio would time them.
    private fun lines(
        secondStart: Double,
        thirdStart: Double,
        fourthStart: Double? = null,
    ): String = listOfNotNull(
        """{"n": 1, "speaker": "guide", "start": 0.0, "end": $secondStart, "text": "one"}""",
        """{"n": 2, "speaker": "guide", "start": $secondStart, "end": $thirdStart, "text": "two"}""",
        """{"n": 3, "speaker": "guide", "start": $thirdStart, "end": ${fourthStart ?: 40.0}, "text": "three"}""",
        fourthStart?.let { start -> """{"n": 4, "speaker": "guide", "start": $start, "end": 50.0, "text": "four"}""" },
    ).joinToString()

    private fun readFixture(name: String): String = requireNotNull(javaClass.getResource("/fixtures/$name")).readText()
}
