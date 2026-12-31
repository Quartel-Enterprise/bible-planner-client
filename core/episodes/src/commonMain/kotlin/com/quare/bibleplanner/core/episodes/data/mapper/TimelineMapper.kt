package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.AnchorDto
import com.quare.bibleplanner.core.episodes.data.dto.ElementDto
import com.quare.bibleplanner.core.episodes.data.dto.EndAnchorDto
import com.quare.bibleplanner.core.episodes.data.dto.EndCardElementDto
import com.quare.bibleplanner.core.episodes.data.dto.GridElementDto
import com.quare.bibleplanner.core.episodes.data.dto.LineAnchorDto
import com.quare.bibleplanner.core.episodes.data.dto.ListElementDto
import com.quare.bibleplanner.core.episodes.data.dto.QuoteElementDto
import com.quare.bibleplanner.core.episodes.data.dto.TimelineDto
import com.quare.bibleplanner.core.episodes.data.dto.TimelineLineDto
import com.quare.bibleplanner.core.episodes.data.dto.TimelinePartDto
import com.quare.bibleplanner.core.episodes.data.dto.TimelineSceneDto
import com.quare.bibleplanner.core.episodes.data.dto.TitleElementDto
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/*
 * Why: anchors point at script lines so one set of visuals fits every language; they are turned into
 * this language's seconds once, here, so the resolver only compares numbers.
 */
internal class TimelineMapper(
    private val json: Json,
) {
    fun toModel(
        dto: TimelineDto,
        imageUrl: (String) -> String,
    ): EpisodeTimelineModel {
        val lines = dto.lines.associateBy(TimelineLineDto::number)
        val episodeEnd = dto.lines.maxOfOrNull(TimelineLineDto::end)
        return EpisodeTimelineModel(
            title = dto.episode.title,
            speakers = dto.speakers,
            lines = dto.lines.map(::toLine),
            cues = dto.cues.map { cue ->
                TimelineCueModel(
                    startSeconds = cue.start,
                    endSeconds = cue.end,
                    text = cue.text,
                    speakerId = cue.speaker,
                )
            },
            scenes = dto.scenes.mapNotNull { scene ->
                toScene(
                    dto = scene,
                    lines = lines,
                    episodeEnd = episodeEnd,
                    imageUrl = imageUrl,
                )
            },
            elements = dto.elements.mapNotNull { element ->
                toElement(
                    json = element,
                    lines = lines,
                )
            },
            parts = toParts(
                parts = (dto.parts as? JsonArray).orEmpty(),
                lines = lines,
            ),
        )
    }

    // Why: a part that can't be read, has no title, points at a missing line or comes out of order is skipped.
    private fun toParts(
        parts: List<JsonElement>,
        lines: Map<Int, TimelineLineDto>,
    ): List<TimelinePartModel> {
        val result = mutableListOf<TimelinePartModel>()
        parts.forEach { json ->
            val part = toPartOrNull(
                json = json,
                lines = lines,
            ) ?: return@forEach
            val previous = result.lastOrNull()
            if (previous == null || part.lineNumber > previous.lineNumber) result.add(part)
        }
        return result
    }

    private fun toPartOrNull(
        json: JsonElement,
        lines: Map<Int, TimelineLineDto>,
    ): TimelinePartModel? {
        if (json !is JsonObject) return null
        // Why: a SerializationException is an IllegalArgumentException, as is a missing or malformed field.
        val dto = try {
            this.json.decodeFromJsonElement(TimelinePartDto.serializer(), json)
        } catch (_: IllegalArgumentException) {
            return null
        }
        // Why: a part starts where its line starts, so its anchor's fraction is ignored (the contract writes none).
        val anchor = dto.from as? LineAnchorDto ?: return null
        val line = lines[anchor.line] ?: return null
        val title = dto.title.trim().takeIf(String::isNotEmpty) ?: return null
        return TimelinePartModel(
            title = title,
            lineNumber = line.number,
            startSeconds = line.start,
        )
    }

    private fun toLine(dto: TimelineLineDto): TimelineLineModel = TimelineLineModel(
        number = dto.number,
        speakerId = dto.speaker,
        startSeconds = dto.start,
        endSeconds = dto.end,
        text = dto.text,
    )

    private fun toScene(
        dto: TimelineSceneDto,
        lines: Map<Int, TimelineLineDto>,
        episodeEnd: Double?,
        imageUrl: (String) -> String,
    ): TimelineSceneModel? {
        val from = dto.from.toSeconds(lines) ?: return null
        // Why: a scene that lasts to the end keeps its slow zoom or pan moving, so it ends with the last line.
        val to = dto.to.toSeconds(lines)?.let { seconds ->
            if (seconds.isInfinite() && episodeEnd != null) episodeEnd else seconds
        } ?: return null
        val url = imageUrl(dto.image)
        return TimelineSceneModel(
            imageUrl = url,
            imageCacheKey = url.toEpisodeFileCacheKey(),
            motion = toMotion(dto.motion),
            fromSeconds = from,
            toSeconds = to,
        )
    }

    private fun toMotion(motion: String): SceneMotionModel = when (motion) {
        MOTION_OUT -> SceneMotionModel.ZOOM_OUT
        MOTION_PAN -> SceneMotionModel.PAN
        else -> SceneMotionModel.ZOOM_IN
    }

    // Why: an element of a type this app doesn't draw yet, or pointing at a missing line, is skipped, not fatal.
    private fun toElement(
        json: JsonObject,
        lines: Map<Int, TimelineLineDto>,
    ): TimelineElementModel? {
        // Why: a SerializationException is an IllegalArgumentException, as is a missing or malformed field.
        val dto = try {
            this.json.decodeFromJsonElement(ElementDto.serializer(), json)
        } catch (_: IllegalArgumentException) {
            return null
        }
        val from = dto.from.toSeconds(lines) ?: return null
        val to = dto.to.toSeconds(lines) ?: return null
        return when (dto) {
            is TitleElementDto -> TimelineElementModel.Title(
                kicker = dto.kicker,
                title = dto.title,
                reference = dto.reference,
                fromSeconds = from,
                toSeconds = to,
            )

            is QuoteElementDto -> TimelineElementModel.Quote(
                text = dto.text.toUnquotedText(),
                reference = dto.reference,
                fromSeconds = from,
                toSeconds = to,
            )

            is GridElementDto -> TimelineElementModel.Grid(
                rows = dto.rows.mapNotNull { row ->
                    // Why: a row with no anchor appears with the grid; one anchored to a missing line is broken.
                    val appearsAt = if (row.at == null) from else row.at.toSeconds(lines) ?: return@mapNotNull null
                    TimelineGridRowModel(
                        label = row.label,
                        appearsAtSeconds = appearsAt,
                        cells = row.cells.map { cell ->
                            TimelineGridCellModel(
                                kicker = cell.kicker,
                                text = cell.text,
                            )
                        },
                    )
                },
                highlights = dto.highlights.orEmpty().mapNotNull { highlight ->
                    val highlightFrom = highlight.from.toSeconds(lines) ?: return@mapNotNull null
                    val highlightTo = highlight.to.toSeconds(lines) ?: return@mapNotNull null
                    TimelineGridHighlightModel(
                        column = highlight.column,
                        fromSeconds = highlightFrom,
                        toSeconds = highlightTo,
                    )
                },
                fromSeconds = from,
                toSeconds = to,
            )

            is ListElementDto -> TimelineElementModel.ItemList(
                heading = dto.heading,
                items = dto.items.mapNotNull { item ->
                    val appearsAt = if (item.at == null) from else item.at.toSeconds(lines) ?: return@mapNotNull null
                    TimelineListItemModel(
                        text = item.text,
                        caption = item.caption,
                        appearsAtSeconds = appearsAt,
                    )
                },
                fromSeconds = from,
                toSeconds = to,
            )

            is EndCardElementDto -> TimelineElementModel.EndCard(
                title = dto.title,
                subtitle = dto.subtitle,
                fromSeconds = from,
                toSeconds = to,
            )
        }
    }

    private fun AnchorDto.toSeconds(lines: Map<Int, TimelineLineDto>): Double? = when (this) {
        EndAnchorDto -> Double.POSITIVE_INFINITY

        is LineAnchorDto -> lines[line]?.let { anchoredLine ->
            anchoredLine.start + (anchoredLine.end - anchoredLine.start) * at
        }
    }

    private companion object {
        const val MOTION_OUT = "out"
        const val MOTION_PAN = "pan"
    }
}
