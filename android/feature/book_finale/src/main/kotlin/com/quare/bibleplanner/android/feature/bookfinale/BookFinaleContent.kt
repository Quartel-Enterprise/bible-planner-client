package com.quare.bibleplanner.android.feature.bookfinale

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.sheet.SheetCloseButton
import com.quare.bibleplanner.android.designsystem.sheet.SheetOrSidePanel
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState

private const val COVER_ASPECT_RATIO = 4f / 3f
private const val MAX_COVER_HEIGHT_SHARE = 0.55f
private const val CLOSE_BUTTON_GROUND_ALPHA = 0.86f
private val twoColumnsMinWidth = 480.dp
private val coverCardShape = RoundedCornerShape(20.dp)

@Composable
internal fun BookFinaleContent(
    bookId: BookId,
    uiState: BookFinaleUiState,
    onEvent: (BookFinaleUiEvent) -> Unit,
) {
    val sheetCloseGuard = rememberSheetCloseGuard()
    val onDismiss = { onEvent(BookFinaleUiEvent.OnDismiss) }
    // Why: closing it counts as seen, and the cover would jump to its finished picture while the sheet leaves.
    var shownState by remember { mutableStateOf(uiState) }
    LaunchedEffect(uiState, sheetCloseGuard.isClosing) {
        if (!sheetCloseGuard.isClosing) shownState = uiState
    }
    // Why: a phone turned meanwhile moves the cover beside the text, and a new one would start the finale over.
    val cover = remember(bookId) {
        movableContentOf { state: BookFinaleUiState, modifier: Modifier ->
            BookFinaleCoverImage(
                bookId = bookId,
                state = state as? BookFinaleUiState.Loaded,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
    }
    SheetOrSidePanel(
        sheetCloseGuard = sheetCloseGuard,
        onDismiss = onDismiss,
        hasDragHandle = false,
    ) {
        BoxWithConstraints(modifier = Modifier.blockPointerInput(isBlocked = sheetCloseGuard.isClosing)) {
            val text: @Composable () -> Unit = {
                BookFinaleText(
                    bookId = bookId,
                    coverPassages = (shownState as? BookFinaleUiState.Loaded)?.coverPassages.orEmpty(),
                    onContinueClick = { sheetCloseGuard.close { onEvent(BookFinaleUiEvent.OnContinueClick) } },
                )
            }
            val closeButton: @Composable (modifier: Modifier) -> Unit = { modifier ->
                SheetCloseButton(
                    onClick = { sheetCloseGuard.close(onDismiss) },
                    modifier = modifier,
                )
            }
            // Why: a phone on its side, or half of a folded one, has no height for the picture above the text.
            if (maxWidth >= twoColumnsMinWidth && maxWidth > maxHeight) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    cover(
                        shownState,
                        Modifier
                            .weight(1f)
                            .aspectRatio(COVER_ASPECT_RATIO)
                            .clip(coverCardShape),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                    ) {
                        closeButton(Modifier.align(Alignment.End))
                        Box(modifier = Modifier.verticalScroll(rememberScrollState())) { text() }
                    }
                }
            } else {
                Column {
                    Box {
                        cover(
                            shownState,
                            Modifier
                                .fillMaxWidth()
                                .height(
                                    minOf(
                                        this@BoxWithConstraints.maxWidth / COVER_ASPECT_RATIO,
                                        this@BoxWithConstraints.maxHeight * MAX_COVER_HEIGHT_SHARE,
                                    ),
                                ),
                        )
                        closeButton(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = CLOSE_BUTTON_GROUND_ALPHA),
                                    shape = CircleShape,
                                ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 24.dp,
                                top = 20.dp,
                                end = 24.dp,
                                bottom = 24.dp,
                            ),
                    ) {
                        text()
                    }
                }
            }
        }
    }
}
