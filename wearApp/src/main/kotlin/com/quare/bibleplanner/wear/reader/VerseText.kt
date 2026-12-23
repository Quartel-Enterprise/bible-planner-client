package com.quare.bibleplanner.wear.reader

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.wear.theme.scriptureFontFamily

@Composable
internal fun VerseText(verse: WatchVerseModel) {
    val numberStyle = MaterialTheme.typography.labelSmall
        .toSpanStyle()
        .merge(SpanStyle(color = MaterialTheme.colorScheme.primary))
    Text(
        text = buildAnnotatedString {
            withStyle(numberStyle) { append("${verse.number} ") }
            append(verse.text)
        },
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start,
        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = scriptureFontFamily),
    )
}
