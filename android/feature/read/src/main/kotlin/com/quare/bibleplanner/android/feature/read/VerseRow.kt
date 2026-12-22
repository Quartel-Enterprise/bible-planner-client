package com.quare.bibleplanner.android.feature.read

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.theme.toFontFamily
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.VerseNoteMarkUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel

// Why: the reading ruler sizes its band from it, so the band keeps covering whole lines.
internal const val VERSE_LINE_HEIGHT_RATIO = 1.75f
private const val HEADING_FONT_SIZE_RATIO = 0.94f
private const val DIMMED_ALPHA = 0.22f
private const val FLASH_MAX_ALPHA = 0.22f
private const val LISTENING_ALPHA = 0.12f
private const val LISTENING_FADE_MILLIS = 450
private val flashCornerRadius = 8.dp

@Composable
internal fun VerseRow(
    chapter: ChapterRef,
    verse: VerseUiModel,
    phraseStart: Int?,
    phraseEnd: Int?,
    settings: ReaderSettingsModel,
    placements: VerseTextPlacements,
    stylusStroke: StylusStrokeState,
    onPhraseEvent: (ReadPhraseUiEvent) -> Unit,
    onClick: () -> Unit,
    onNoteIconClick: (VerseNoteMarkUiModel) -> Unit,
    modifier: Modifier = Modifier,
    isNoteMarkShown: Boolean = settings.isNoteIconEnabled,
    isDimmed: Boolean = false,
    isListening: Boolean = false,
    listeningHeadingWord: IntRange? = null,
    listeningWord: IntRange? = null,
    flashAlpha: (() -> Float)? = null,
) {
    val fontSize = settings.fontSizeSp.sp
    val textStyle = TextStyle(
        fontFamily = settings.font.toFontFamily(),
        fontSize = fontSize,
        lineHeight = fontSize * VERSE_LINE_HEIGHT_RATIO,
        /*
         * Why: Compose trims leading above the first and below the last line by default, so
         * verses sat closer than their own lines; Trim.None keeps one even rhythm.
         */
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Proportional,
            trim = LineHeightStyle.Trim.None,
        ),
        color = MaterialTheme.colorScheme.onSurface,
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val listeningAlpha by animateFloatAsState(
        targetValue = if (isListening) LISTENING_ALPHA else 0f,
        animationSpec = tween(LISTENING_FADE_MILLIS),
    )
    Column(
        modifier = modifier
            .alpha(if (isDimmed) DIMMED_ALPHA else 1f)
            .drawBehind {
                if (listeningAlpha > 0f) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = listeningAlpha),
                        cornerRadius = CornerRadius(flashCornerRadius.toPx()),
                    )
                }
                flashAlpha?.let { alpha ->
                    drawRoundRect(
                        color = primaryColor.copy(alpha = alpha() * FLASH_MAX_ALPHA),
                        cornerRadius = CornerRadius(flashCornerRadius.toPx()),
                    )
                }
            },
    ) {
        val noteMark = verse.noteMark?.takeIf { isNoteMarkShown }
        val isNoteLinkedThroughHeading = noteMark?.position?.isLinkedAbove == true
        verse.heading?.let { heading ->
            /*
             * Why: the heading titles the section, so it stays out of the tap target (it would pick
             * an arbitrary verse) and is selectable so the title can be copied.
             */
            SelectionContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isNoteLinkedThroughHeading) Modifier.drawVerseNoteLink(primaryColor) else Modifier),
            ) {
                Text(
                    modifier = Modifier.padding(
                        top = 18.dp,
                        bottom = 2.dp,
                        end = if (isNoteLinkedThroughHeading) verseNoteIndicatorWidth else 0.dp,
                    ),
                    text = heading.withListeningWord(
                        word = listeningHeadingWord,
                        style = listeningWordStyle(),
                    ),
                    style = textStyle,
                    fontSize = fontSize * HEADING_FONT_SIZE_RATIO,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val interactionSource = remember { MutableInteractionSource() }
        val rowCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
        Box(
            modifier = Modifier
                .provideVerseTop()
                .fillMaxWidth()
                .onPlaced { rowCoordinates.value = it }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        ) {
            VerseLine(
                modifier = Modifier.padding(end = if (noteMark == null) 0.dp else verseNoteIndicatorWidth),
                chapter = chapter,
                verse = verse,
                phraseStart = phraseStart,
                phraseEnd = phraseEnd,
                listeningWord = listeningWord,
                fontSizeSp = settings.fontSizeSp,
                textStyle = textStyle,
                placements = placements,
                stylusStroke = stylusStroke,
                onPhraseEvent = onPhraseEvent,
                onTextPress = { positionInRoot ->
                    interactionSource.emitTap(rowCoordinates.value.toLocal(positionInRoot))
                },
            )
            /*
             * Why: the ripple goes over the highlights, and is cut in a layer of its own, since a clip on the row would
             * cut the phrase's handles too.
             */
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .indication(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                    ),
            )
            noteMark?.let { safeNoteMark ->
                /*
                 * Why: matchParentSize lets the mark span the whole row, padding included, so the
                 * bar of a note over several verses joins the next row without a gap.
                 */
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    VerseNoteIndicator(
                        position = safeNoteMark.position,
                        isHandwritten = safeNoteMark.isHandwritten,
                        firstLineHeight = with(LocalDensity.current) { textStyle.lineHeight.toDp() },
                        rowVerticalPadding = verseVerticalPadding,
                        onClick = { onNoteIconClick(safeNoteMark) },
                    )
                }
            }
        }
    }
}

private fun LayoutCoordinates?.toLocal(positionInRoot: Offset): Offset? =
    this?.takeIf(LayoutCoordinates::isAttached)?.let { coordinates ->
        coordinates.localPositionOf(
            sourceCoordinates = coordinates.findRootCoordinates(),
            relativeToSource = positionInRoot,
        )
    }

// Why: the words take their own taps, so the row's click never sees them, and shows no press by itself.
private fun MutableInteractionSource.emitTap(position: Offset?) {
    val press = PressInteraction.Press(position ?: return)
    tryEmit(press)
    tryEmit(PressInteraction.Release(press))
}
