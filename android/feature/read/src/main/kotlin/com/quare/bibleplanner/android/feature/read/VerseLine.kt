package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.stylusHoverIcon
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.highlight.toBackgroundColor
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.findWordsInVerse
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.VersePhraseSpanUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import com.quare.bibleplanner.feature.read.presentation.model.getColoredSelectedSpans
import com.quare.bibleplanner.feature.read.presentation.model.getUncoloredSelectedSpans

internal val verseVerticalPadding = 6.dp
private const val VERSE_NUMBER_ALPHA = 0.55f
private const val VERSE_NUMBER_FONT_SIZE_RATIO = 0.68f
private const val VERSE_NUMBER_WIDTH_RATIO = 1.2f
private const val SELECTION_UNDERLINE_OFFSET_RATIO = 0.14f
private const val PHRASE_TINT_ALPHA = 0.25f
private val selectionUnderlineDotWidth = 1.6.dp
private val selectionUnderlineDotGap = 3.dp

@Composable
internal fun VerseLine(
    chapter: ChapterRef,
    verse: VerseUiModel,
    phraseStart: Int?,
    phraseEnd: Int?,
    listeningWord: IntRange?,
    fontSizeSp: Float,
    textStyle: TextStyle,
    placements: VerseTextPlacements,
    stylusStroke: StylusStrokeState,
    onPhraseEvent: (ReadPhraseUiEvent) -> Unit,
    onTextPress: (positionInRoot: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontSize = textStyle.fontSize
    /*
     * Why: align by baseline, not top: the 1.75 line height puts the first baseline well
     * below the box top, and a fixed offset would drift with text size.
     */
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(
            modifier = Modifier
                .widthIn(min = (fontSizeSp * VERSE_NUMBER_WIDTH_RATIO).dp)
                .alignByBaseline()
                .alpha(VERSE_NUMBER_ALPHA),
            text = verse.number.toString(),
            fontFamily = displaySerifFontFamily,
            fontSize = fontSize * VERSE_NUMBER_FONT_SIZE_RATIO,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
        )
        val placement = remember { VerseTextPlacement() }
        DisposableEffect(placements, chapter, verse.number) {
            placements.add(
                chapter = chapter,
                verseNumber = verse.number,
                placement = placement,
            )
            onDispose {
                placements.remove(
                    chapter = chapter,
                    verseNumber = verse.number,
                    placement = placement,
                )
            }
        }
        val handleColor = MaterialTheme.colorScheme.primary
        val underlinedSpans = remember(verse) { verse.getUnderlinedSpans() }
        // Why: derived, so each frame of the mark's fade redraws it without looking for its words again.
        val strokeWords by remember(stylusStroke, chapter, verse) {
            derivedStateOf {
                stylusStroke.stroke
                    ?.takeIf { stroke -> stroke.chapter == chapter }
                    ?.findWordsInVerse(
                        verseNumber = verse.number,
                        text = verse.text,
                    )
            }
        }
        Text(
            // Why: the gestures come before the padding, so the gap between two verses still counts as text.
            modifier = Modifier
                .weight(1f)
                .alignByBaseline()
                .pointerHoverIcon(PointerIcon.Text)
                .stylusHoverIcon(PointerIcon.Text)
                .verseTextGestures(
                    chapter = chapter,
                    placements = placements,
                    onEvent = onPhraseEvent,
                    onPress = onTextPress,
                ).padding(vertical = verseVerticalPadding)
                .onPlaced { coordinates -> placement.coordinates = coordinates }
                .drawWithContent {
                    drawContent()
                    val layout = placement.layout ?: return@drawWithContent
                    strokeWords?.let { words ->
                        drawStylusMark(
                            layout = layout,
                            words = words,
                            color = handleColor.copy(alpha = PHRASE_TINT_ALPHA * stylusStroke.alpha),
                        )
                    }
                    underlinedSpans.forEach { span ->
                        drawSelectionUnderline(
                            layout = layout,
                            span = span,
                            fontSize = fontSize,
                            color = textStyle.color,
                        )
                    }
                    listOfNotNull(
                        phraseStart?.let { offset ->
                            layout.getHandleCaret(
                                offset = offset,
                                isEnd = false,
                            )
                        },
                        phraseEnd?.let { offset ->
                            layout.getHandleCaret(
                                offset = offset,
                                isEnd = true,
                            )
                        },
                    ).forEach { caret ->
                        drawPhraseHandle(
                            caret = caret,
                            color = handleColor,
                        )
                    }
                },
            text = verse.getPaintedText().withListeningWord(
                word = listeningWord,
                style = listeningWordStyle(),
            ),
            style = textStyle,
            onTextLayout = { layout -> placement.layout = layout },
        )
    }
}

private fun DrawScope.drawStylusMark(
    layout: TextLayoutResult,
    words: IntRange,
    color: Color,
) {
    // Why: for a frame after the version changes, the layout still is the older text's.
    if (words.last >= layout.layoutInput.text.length) return
    layout
        .getLineRects(
            start = words.first,
            endExclusive = words.last + 1,
        ).forEach { rect ->
            drawRect(
                color = color,
                topLeft = rect.topLeft,
                size = rect.size,
            )
        }
}

private fun VerseUiModel.getUnderlinedSpans(): List<VersePhraseSpanUiModel> = if (isSelected) {
    listOf(
        VersePhraseSpanUiModel(
            start = 0,
            endExclusive = text.length,
        ),
    )
} else {
    getColoredSelectedSpans()
}

private fun DrawScope.drawSelectionUnderline(
    layout: TextLayoutResult,
    span: VersePhraseSpanUiModel,
    fontSize: TextUnit,
    color: Color,
) {
    // Why: for a frame after the version changes, the layout still is the older text's.
    val end = span.endExclusive.coerceAtMost(layout.layoutInput.text.length)
    if (span.start >= end) return
    val offsetPx = fontSize.toPx() * SELECTION_UNDERLINE_OFFSET_RATIO
    val dotWidthPx = selectionUnderlineDotWidth.toPx()
    val pathEffect = PathEffect.dashPathEffect(floatArrayOf(dotWidthPx, selectionUnderlineDotGap.toPx()))
    val firstLine = layout.getLineForOffset(span.start)
    layout
        .getLineRects(
            start = span.start,
            endExclusive = end,
        ).forEachIndexed { index, rect ->
            val y = layout.getLineBaseline(firstLine + index) + offsetPx
            drawLine(
                color = color,
                start = Offset(
                    x = rect.left,
                    y = y,
                ),
                end = Offset(
                    x = rect.right,
                    y = y,
                ),
                strokeWidth = dotWidthPx,
                cap = StrokeCap.Round,
                pathEffect = pathEffect,
            )
        }
}

/*
 * Why: a span background hugs the words on every line like a marker, unlike a background on the whole Text. The later
 * span wins, so a phrase's colour covers the whole verse's.
 */
@Composable
private fun VerseUiModel.getPaintedText(): AnnotatedString {
    val verseColor = highlightColor?.toBackgroundColor()
    val rangeColors = highlightRanges.map { range -> range to range.color.toBackgroundColor() }
    val selectionTint = MaterialTheme.colorScheme.primary.copy(alpha = PHRASE_TINT_ALPHA)
    return AnnotatedString
        .Builder(text)
        .apply {
            verseColor?.let { color ->
                addBackground(
                    color = color,
                    start = 0,
                    endExclusive = text.length,
                )
            }
            rangeColors.forEach { (range, color) ->
                addBackground(
                    color = color,
                    start = range.start,
                    endExclusive = range.endExclusive,
                )
            }
            getUncoloredSelectedSpans().forEach { span ->
                addBackground(
                    color = selectionTint,
                    start = span.start,
                    endExclusive = span.endExclusive,
                )
            }
        }.toAnnotatedString()
}

private fun AnnotatedString.Builder.addBackground(
    color: Color,
    start: Int,
    endExclusive: Int,
) {
    addStyle(
        style = SpanStyle(background = color),
        start = start,
        end = endExclusive,
    )
}
