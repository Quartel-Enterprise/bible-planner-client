package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineCueModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridCellModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridHighlightModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridRowModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.math.ceil

/*
 * Why: what the player draws of Genesis' free introduction, from its published script (bible-planner-media): the scene
 * of the book's origins and the lines said over it. A screenshot holds one line; the store video plays the passage
 * that lays out the book's three parts, at the pace of the episode, and starts it over, so a recording that begins a few
 * seconds late on a slow emulator still finds it being read.
 */
internal enum class StoreScreenshotsTimeline {
    STILL,
    PLAYING,
    ;

    private val lineStarts = listOf(0.0, 2.4, 5.4, 9.2)
    private val partChapters = listOf("1–11", "12–36", "37–50")

    fun create(
        title: String,
        language: Language,
        sceneUrl: String,
        seconds: Double,
    ): EpisodeTimelineModel = EpisodeTimelineModel(
        title = title,
        speakers = emptyMap(),
        lines = emptyList(),
        cues = when (this) {
            STILL -> listOf(
                createCue(
                    text = getOriginsLines(language).last(),
                    from = 0.0,
                    to = seconds,
                ),
            )

            PLAYING -> getPassageStarts(seconds).flatMap { passageStart ->
                getOriginsLines(language).mapIndexed { index, text ->
                    createCue(
                        text = text,
                        from = passageStart + lineStarts[index],
                        to = passageStart + lineStarts.getOrElse(index + 1) { PASSAGE_SECONDS },
                    )
                }
            }
        },
        scenes = listOf(
            TimelineSceneModel(
                imageUrl = sceneUrl,
                imageCacheKey = SCENE,
                motion = SceneMotionModel.ZOOM_IN,
                fromSeconds = 0.0,
                toSeconds = seconds,
            ),
        ),
        elements = if (this == PLAYING) {
            getPassageStarts(seconds).map { passageStart -> createParts(language, passageStart) }
        } else {
            emptyList()
        },
        parts = emptyList(),
    )

    private fun getPassageStarts(seconds: Double): List<Double> =
        List(ceil(seconds / PASSAGE_SECONDS).toInt()) { passage -> passage * PASSAGE_SECONDS }

    private fun createParts(
        language: Language,
        passageStart: Double,
    ): TimelineElementModel = TimelineElementModel.Grid(
        rows = listOf(
            TimelineGridRowModel(
                label = getBookName(language),
                appearsAtSeconds = passageStart + PARTS_SECONDS,
                cells = getPartNames(language).mapIndexed { index, name ->
                    TimelineGridCellModel(
                        kicker = "${if (language == Language.ENGLISH) "Chs." else "Caps."} ${partChapters[index]}",
                        text = name,
                    )
                },
            ),
        ),
        highlights = listOf(
            TimelineGridHighlightModel(
                column = 0,
                fromSeconds = passageStart + ORIGINS_SECONDS,
                toSeconds = passageStart + PASSAGE_SECONDS,
            ),
        ),
        fromSeconds = passageStart + PARTS_SECONDS,
        toSeconds = passageStart + PASSAGE_SECONDS,
    )

    private fun createCue(
        text: String,
        from: Double,
        to: Double,
    ): TimelineCueModel = TimelineCueModel(
        startSeconds = from,
        endSeconds = to,
        text = text,
        speakerId = null,
    )

    private fun getBookName(language: Language): String = when (language) {
        Language.ENGLISH -> "Genesis"
        Language.PORTUGUESE_BRAZIL -> "Gênesis"
        Language.SPANISH -> "Génesis"
    }

    private fun getPartNames(language: Language): List<String> = when (language) {
        Language.ENGLISH -> listOf("The origins", "The patriarchs", "Joseph")
        Language.PORTUGUESE_BRAZIL -> listOf("As origens", "Os patriarcas", "José")
        Language.SPANISH -> listOf("Los orígenes", "Los patriarcas", "José")
    }

    private fun getOriginsLines(language: Language): List<String> = when (language) {
        Language.ENGLISH -> listOf(
            "You can split it into three big parts.",
            "The first, chapters one to eleven, is the origins:",
            "creation, the fall, the flood and the tower of Babel.",
            "It's the story of all humanity.",
        )

        Language.PORTUGUESE_BRAZIL -> listOf(
            "Dá para dividir em três grandes partes.",
            "A primeira, do capítulo um ao onze, são as origens:",
            "a criação, a queda, o dilúvio e a torre de Babel.",
            "É a história da humanidade inteira.",
        )

        Language.SPANISH -> listOf(
            "Se puede dividir en tres grandes partes.",
            "La primera, del capítulo uno al once, son los orígenes:",
            "la creación, la caída, el diluvio y la torre de Babel.",
            "Es la historia de toda la humanidad.",
        )
    }

    companion object {
        const val SCENE = "origins"
        private const val PARTS_SECONDS = 0.6
        private const val ORIGINS_SECONDS = 2.4
        private const val PASSAGE_SECONDS = 12.0
    }
}
