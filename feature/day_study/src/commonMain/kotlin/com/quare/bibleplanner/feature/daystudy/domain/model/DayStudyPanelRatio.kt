package com.quare.bibleplanner.feature.daystudy.domain.model

/*
 * Why: the share of the width the reader keeps beside its pane. A share rather than a width, so a pane the person
 * dragged keeps its proportion when the window changes; until they drag it, the pane opens at a width of its own,
 * which leaves the rest of a big window to the text.
 */
object DayStudyPanelRatio {
    const val DEFAULT = 0.4f
    const val MIN = 0.3f
    const val MAX = 0.8f
    private const val MIN_PANE_WIDTH = 280f

    // Why: the largest share would leave a slit of a pane on the narrowest windows that have one.
    fun getRange(windowWidth: Float): ClosedFloatingPointRange<Float> {
        val largestShare = (1f - MIN_PANE_WIDTH / windowWidth).coerceIn(
            minimumValue = MIN,
            maximumValue = MAX,
        )
        return MIN..largestShare
    }

    // Why: the widths are in dp or points; savedFraction is null until the person drags the divider.
    fun getReadingFraction(
        savedFraction: Float?,
        windowWidth: Float,
        defaultPaneWidth: Float,
    ): Float = (savedFraction ?: (1f - defaultPaneWidth / windowWidth)).coerceIn(getRange(windowWidth))
}
