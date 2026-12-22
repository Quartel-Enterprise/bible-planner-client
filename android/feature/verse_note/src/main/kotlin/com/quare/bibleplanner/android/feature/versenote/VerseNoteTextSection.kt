package com.quare.bibleplanner.android.feature.versenote

import android.os.Build
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val TABLET_MIN_WIDTH_DP = 600

@Composable
internal fun VerseNoteTextSection(
    textFieldState: TextFieldState,
    minHeight: Dp,
    isFocusRequested: Boolean,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester, isFocusRequested) {
        if (isFocusRequested) focusRequester.requestFocus()
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            state = textFieldState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .focusRequester(focusRequester),
            placeholder = { Text(text = stringResource(R.string.verse_note_placeholder)) },
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
        )
        if (canWriteInFieldWithStylus()) {
            Text(
                text = stringResource(R.string.verse_note_stylus_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/*
 * Why: the field itself needs nothing: Compose starts the system's stylus handwriting in every text field from Android
 * 14 on. This only decides whether to mention it: on a screen people use a stylus with, and with a keyboard that reads it.
 */
@Composable
private fun canWriteInFieldWithStylus(): Boolean {
    val context = LocalContext.current
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= TABLET_MIN_WIDTH_DP
    return remember(context, isTablet) {
        isTablet &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            context.getSystemService(InputMethodManager::class.java)?.isStylusHandwritingAvailable == true
    }
}
