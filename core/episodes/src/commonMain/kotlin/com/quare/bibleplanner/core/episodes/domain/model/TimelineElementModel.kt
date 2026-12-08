package com.quare.bibleplanner.core.episodes.domain.model

// Why: the closed set the media pipeline draws; "toSeconds" is infinite for an element that stays until the end.
sealed interface TimelineElementModel {
    val fromSeconds: Double
    val toSeconds: Double

    data class Title(
        val kicker: String?,
        val title: String,
        val reference: String?,
        override val fromSeconds: Double,
        override val toSeconds: Double,
    ) : TimelineElementModel

    data class Quote(
        val text: String,
        val reference: String?,
        override val fromSeconds: Double,
        override val toSeconds: Double,
    ) : TimelineElementModel

    data class Grid(
        val rows: List<TimelineGridRowModel>,
        val highlights: List<TimelineGridHighlightModel>,
        override val fromSeconds: Double,
        override val toSeconds: Double,
    ) : TimelineElementModel

    data class ItemList(
        val heading: String?,
        val items: List<TimelineListItemModel>,
        override val fromSeconds: Double,
        override val toSeconds: Double,
    ) : TimelineElementModel

    data class EndCard(
        val title: String,
        val subtitle: String?,
        override val fromSeconds: Double,
        override val toSeconds: Double,
    ) : TimelineElementModel
}
