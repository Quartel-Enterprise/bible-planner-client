package com.quare.bibleplanner.android.feature.connectwatch

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiState

private val cellShape = RoundedCornerShape(12.dp)
private val cellSpacing = 8.dp
private val cellMaxWidth = 46.dp
private val cellMinHeight = 56.dp
private val cellBorderWidth = 1.dp
private val highlightedCellBorderWidth = 2.dp
private val hiddenTextStyle = TextStyle(color = Color.Transparent)
private val hiddenCursorBrush = SolidColor(Color.Transparent)
private val hiddenSelectionColors = TextSelectionColors(
    handleColor = Color.Transparent,
    backgroundColor = Color.Transparent,
)

/*
 * Why: one text field drawn as six cells, not six fields: a pasted code fills them all, the keyboard's delete walks
 * back through them and a screen reader hears one code instead of six unnamed letters.
 */
@Composable
internal fun WatchCodeField(
    textFieldState: TextFieldState,
    isReadOnly: Boolean,
    errorMessage: String?,
    onConnect: () -> Unit,
) {
    val label = stringResource(R.string.connect_watch_code_label)
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }
    // Why: the cursor can't be seen, so a tap on a cell never leaves it in the middle of the code.
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.selection to textFieldState.text.length }.collect { (selection, codeLength) ->
            if (selection.collapsed && selection.end != codeLength) {
                textFieldState.edit { placeCursorAtEnd() }
            }
        }
    }
    // Why: the cells draw the code, so the text, the cursor and the selection of the field over them are clear.
    CompositionLocalProvider(
        LocalTextSelectionColors provides hiddenSelectionColors,
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        BasicTextField(
            state = textFieldState,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics {
                    contentDescription = label
                    errorMessage?.let { safeErrorMessage -> error(safeErrorMessage) }
                },
            // Why: not disabled, which would take the focus, and the keyboard a refused code needs right back.
            readOnly = isReadOnly,
            inputTransformation = WatchCodeInputTransformation,
            textStyle = hiddenTextStyle,
            cursorBrush = hiddenCursorBrush,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = { onConnect() },
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactionSource,
            decorator = { innerTextField ->
                Box {
                    CodeCellsRow(
                        code = textFieldState.text.toString(),
                        isFocused = isFocused,
                        isError = errorMessage != null,
                    )
                    // Why: the long press menu, with its Paste, only shows where the field's own text is laid out.
                    Box(modifier = Modifier.matchParentSize()) {
                        innerTextField()
                    }
                }
            },
        )
    }
}

@Composable
private fun CodeCellsRow(
    code: String,
    isFocused: Boolean,
    isError: Boolean,
) {
    Row(
        // Why: the field already tells a screen reader the whole code, so the drawn cells stay silent.
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(
            space = cellSpacing,
            alignment = Alignment.CenterHorizontally,
        ),
    ) {
        repeat(ConnectWatchUiState.CODE_LENGTH) { index ->
            CodeCell(
                modifier = Modifier
                    .weight(
                        weight = 1f,
                        fill = false,
                    ).widthIn(max = cellMaxWidth)
                    .fillMaxWidth(),
                character = code.getOrNull(index)?.toString().orEmpty(),
                isCurrent = isFocused && index == code.length,
                isError = isError,
            )
        }
    }
}

@Composable
private fun CodeCell(
    character: String,
    isCurrent: Boolean,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = cellMinHeight)
            .border(
                width = if (isError || isCurrent) highlightedCellBorderWidth else cellBorderWidth,
                color = getCellBorderColor(
                    isCurrent = isCurrent,
                    isError = isError,
                ),
                shape = cellShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = character,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun getCellBorderColor(
    isCurrent: Boolean,
    isError: Boolean,
): Color = when {
    isError -> MaterialTheme.colorScheme.error
    isCurrent -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.outline
}
