package com.quare.bibleplanner.wear.listening

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.wear.theme.scriptureFontFamily
import kotlin.math.ceil

/*
 * Why: a verse longer than the space it has scrolls by itself, so the word being read is always on screen. Without a word
 * to follow, the finger scrolls it. Only whole lines are shown, since the space left depends on the watch and its text size.
 */
@Composable
internal fun ReadVerseText(
    text: String,
    readRange: IntRange?,
    isWordHighlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    // Why: kept from one verse to the next, so a new verse isn't drawn for a frame at the style's height before its layout.
    var measuredLineHeightPx by remember { mutableStateOf<Float?>(null) }
    val style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptureFontFamily)
    // Why: the font is taller than the style's line height, which would cut the bottom of the letters of the last line.
    val lineHeight = with(LocalDensity.current) {
        measuredLineHeightPx?.toDp() ?: style.lineHeight.toDp()
    }
    val firstChar = readRange?.first ?: 0
    BoxWithConstraints(modifier = modifier) {
        val visibleLines = (maxHeight / lineHeight).toInt().coerceAtLeast(1)
        LaunchedEffect(text, firstChar, layout, visibleLines) {
            layout?.let { result ->
                val line = result.getLineForOffset(firstChar.coerceIn(0, text.length))
                // Why: one line of what was already read stays above, so the eye keeps its place, if there is room for it.
                val firstVisibleLine = if (visibleLines > 1) line - 1 else line
                scrollState.animateScrollTo(result.getLineTop(firstVisibleLine.coerceAtLeast(0)).toInt())
            }
        }
        Text(
            text = buildAnnotatedString {
                append(text)
                if (isWordHighlighted && readRange != null && readRange.last < text.length) {
                    addStyle(
                        style = SpanStyle(
                            color = MaterialTheme.colorScheme.onPrimary,
                            background = MaterialTheme.colorScheme.primary,
                        ),
                        start = readRange.first,
                        end = readRange.last + 1,
                    )
                }
            },
            modifier = Modifier
                .heightIn(max = lineHeight * visibleLines)
                .verticalScroll(
                    state = scrollState,
                    enabled = readRange == null,
                ),
            textAlign = TextAlign.Center,
            onTextLayout = { result ->
                layout = result
                measuredLineHeightPx = ceil(result.size.height / result.lineCount.toFloat())
            },
            style = style,
        )
    }
}
