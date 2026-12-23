package com.quare.bibleplanner.wear.listening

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

private const val VISIBLE_LINES = 3

/*
 * Why: a verse longer than the space it has scrolls by itself, so the word being read is always on screen. Without a word
 * to follow, the finger scrolls it.
 */
@Composable
internal fun ReadVerseText(
    text: String,
    readRange: IntRange?,
    isWordHighlighted: Boolean,
) {
    val scrollState = rememberScrollState()
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptureFontFamily)
    val maxHeight = with(LocalDensity.current) { (style.lineHeight * VISIBLE_LINES).toDp() }
    val firstChar = readRange?.first ?: 0
    LaunchedEffect(text, firstChar, layout) {
        layout?.let { result ->
            val line = result.getLineForOffset(firstChar.coerceIn(0, text.length))
            // Why: one line of what was already read stays above, so the eye keeps its place.
            scrollState.animateScrollTo(result.getLineTop((line - 1).coerceAtLeast(0)).toInt())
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
            .heightIn(max = maxHeight)
            .verticalScroll(
                state = scrollState,
                enabled = readRange == null,
            ),
        textAlign = TextAlign.Center,
        onTextLayout = { result -> layout = result },
        style = style,
    )
}
