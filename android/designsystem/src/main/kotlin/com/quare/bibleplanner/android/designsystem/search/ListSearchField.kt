package com.quare.bibleplanner.android.designsystem.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.text.rememberSyncedTextFieldState

private const val DIMMED_PLACEHOLDER_ALPHA = 0.6f
private val searchBarIconOffset = 4.dp
private val searchFieldMaxWidth = 720.dp

/*
 * Why: a list's search filters the list below it as you type, so it isn't a Material SearchBar. That one only opens an
 * expanded search with results of its own: its collapsed bar blocks the keyboard, and its input field drops focus
 * whenever its state collapses. This is a plain text field drawn as the search bar's pill, with its colors.
 */
@Composable
fun ListSearchField(
    query: String,
    placeholder: String,
    clearContentDescription: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    leadingIcon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isPlaceholderDimmed: Boolean = false,
    onSearch: () -> Unit = {},
    emptyTrailingIcon: (@Composable () -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val searchDescription = stringResource(android.R.string.search_go)
    // Why: the field keeps what is typed and the ViewModel follows it, which also clears it from the ViewModel.
    val synced = rememberSyncedTextFieldState(
        value = query,
        onValueChange = onQueryChange,
    )
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
    ) {
        TextField(
            state = synced.textFieldState,
            // Why: the search bar's field capped its width and was announced as a search, which a text field isn't.
            modifier = Modifier
                .widthIn(max = searchFieldMaxWidth)
                .fillMaxWidth()
                .then(if (focusRequester == null) Modifier else Modifier.focusRequester(focusRequester))
                .semantics { contentDescription = searchDescription },
            placeholder = {
                Text(
                    text = placeholder,
                    modifier = Modifier
                        .then(if (isPlaceholderDimmed) Modifier.alpha(DIMMED_PLACEHOLDER_ALPHA) else Modifier)
                        .fillMaxWidth(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            // Why: a search bar keeps 16dp between its icons and its edges, where a text field keeps 12dp.
            leadingIcon = {
                Box(modifier = Modifier.offset(x = searchBarIconOffset)) { leadingIcon() }
            },
            trailingIcon = {
                Box(modifier = Modifier.offset(x = -searchBarIconOffset)) {
                    if (synced.textFieldState.text.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onClear()
                                // Why: Episodes shows no query while loading, so its clear wouldn't come back.
                                synced.textFieldState.clearText()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = clearContentDescription,
                            )
                        }
                    } else {
                        emptyTrailingIcon?.invoke()
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = {
                // Why: the ViewModel gets the latest typed text before the search, not after it.
                synced.sendLatest()
                onSearch()
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = CircleShape,
            colors = SearchBarDefaults.inputFieldColors().copy(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )
    }
}
