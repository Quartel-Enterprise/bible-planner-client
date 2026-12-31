package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.quare.bibleplanner.android.designsystem.statusbar.LightStatusBarIconsEffect
import com.quare.bibleplanner.android.designsystem.transition.SHARED_COVER_CONTROL_Z_INDEX
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.overSharedCoverOf
import com.quare.bibleplanner.android.designsystem.transition.sharedCoverBoundsOf
import com.quare.bibleplanner.android.designsystem.transition.sharedElementWithRelayoutOf
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookCoverScrollState
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookPageCover
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookPageCoverImage
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import kotlin.math.roundToInt

private const val BUTTON_GROUND_ALPHA = 0.86f
private const val STATUS_BAR_SHADE_ALPHA = 0.5f
private const val STATUS_BAR_SHADE_REACH = 1.6f
private const val MAX_FONT_SCALE_FOR_COUNT = 1.3f
private val buttonRadius = 22.dp
private val buttonsPadding = 8.dp
private val titleStart = 140.dp
private val titleEnd = 64.dp
private val titleShift = 8.dp
private val expandedCheckSize = 34.dp
private val foldedCheckSize = 14.dp
private val expandedCheckPadding = 14.dp
private val foldedCheckPadding = 3.dp

/*
 * Why: it lies over the whole page and only its buttons take touches, so the page scrolls from the drawing too. The
 * folded bar takes them, or a tap on it would open the chapter scrolled under it.
 */
@Composable
internal fun BookDetailsCoverHeader(
    state: BookDetailsUiState.Success,
    cover: BookPageCover,
    scrollState: BookCoverScrollState,
    statusBarHeight: Dp,
    isEdgeToEdge: Boolean,
    isInSidePanel: Boolean,
    containerColor: Color,
    transitionScopes: TransitionScopes?,
    onEvent: (BookDetailsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCoverUnderStatusBar = isEdgeToEdge && statusBarHeight > 0.dp
    if (isCoverUnderStatusBar) {
        CoverStatusBarIconsEffect(
            scrollState = scrollState,
            transitionScopes = transitionScopes,
        )
    }
    // Why: while the files are read, a cover growing from the list must not be hidden by the empty place it grows into.
    val isGroundShown = cover.compositions != null || !isPageEntering(transitionScopes)
    val barBottom = with(LocalDensity.current) { scrollState.geometry.barBottom.toDp() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                isTraversalGroup = true
                traversalIndex = -1f
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barBottom)
                .then(if (scrollState.isFolded) Modifier.pointerInput(Unit) {} else Modifier)
                .background(containerColor),
        ) {
            HorizontalDivider(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = scrollState.barTitleAlpha },
            )
        }
        BookPageCoverImage(
            cover = cover,
            isPaused = scrollState.isFolded,
            getCheckSize = {
                lerp(
                    start = expandedCheckSize,
                    stop = foldedCheckSize,
                    fraction = scrollState.fold,
                )
            },
            getCheckPadding = {
                lerp(
                    start = expandedCheckPadding,
                    stop = foldedCheckPadding,
                    fraction = scrollState.fold,
                )
            },
            modifier = Modifier
                .coverBounds(scrollState)
                .sharedCoverBoundsOf(
                    transitionScopes = transitionScopes,
                    bookIdName = state.id.name,
                ).graphicsLayer {
                    shape = RoundedCornerShape(scrollState.getCoverCornerRadius())
                    clip = true
                }.background(if (isGroundShown) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                .then(
                    if (isCoverUnderStatusBar && isGroundShown) {
                        Modifier.statusBarShade(
                            scrollState = scrollState,
                            statusBarHeight = statusBarHeight,
                        )
                    } else {
                        Modifier
                    },
                ),
        )
        Row(
            modifier = Modifier
                .padding(top = statusBarHeight)
                .fillMaxWidth()
                .height(barBottom - statusBarHeight)
                .overSharedCoverOf(transitionScopes)
                .padding(horizontal = buttonsPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val buttonModifier = Modifier.buttonGround(
                scrollState = scrollState,
                color = containerColor,
            )
            BackButton(
                isInSidePanel = isInSidePanel,
                onClick = { onEvent(BookDetailsUiEvent.OnBackClick) },
                modifier = buttonModifier,
            )
            Spacer(modifier = Modifier.weight(1f))
            FavoriteToggle(
                state = state,
                transitionScopes = transitionScopes,
                onToggle = { onEvent(BookDetailsUiEvent.OnToggleFavorite) },
                modifier = buttonModifier,
            )
        }
        CoverBarTitle(
            state = state,
            scrollState = scrollState,
            modifier = Modifier
                .padding(
                    start = titleStart,
                    top = statusBarHeight,
                    end = titleEnd,
                ).height(barBottom - statusBarHeight),
        )
    }
}

// Why: the page may leave with its cover open, and the screen it goes back to has its own ground under the status bar.
@Composable
private fun CoverStatusBarIconsEffect(
    scrollState: BookCoverScrollState,
    transitionScopes: TransitionScopes?,
) {
    val isOpen by remember(scrollState) { derivedStateOf { scrollState.fold < 0.5f } }
    val targetState = transitionScopes?.animatedVisibilityScope?.transition?.targetState
    if (isOpen && (targetState == null || targetState == EnterExitState.Visible)) {
        LightStatusBarIconsEffect()
    }
}

@Composable
private fun isPageEntering(transitionScopes: TransitionScopes?): Boolean = transitionScopes
    ?.animatedVisibilityScope
    ?.transition
    ?.let { it.targetState == EnterExitState.Visible && it.currentState != EnterExitState.Visible } == true

@Composable
private fun BackButton(
    isInSidePanel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        BookDetailsBackIcon(isInSidePanel = isInSidePanel)
    }
}

@Composable
private fun FavoriteToggle(
    state: BookDetailsUiState.Success,
    transitionScopes: TransitionScopes?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconToggleButton(
        checked = state.isFavorite,
        onCheckedChange = { onToggle() },
        modifier = modifier,
    ) {
        BookDetailsFavoriteIcon(
            isFavorite = state.isFavorite,
            modifier = Modifier.sharedElementWithRelayoutOf(
                transitionScopes = transitionScopes,
                key = "favorite-${state.id.name}",
                zIndexInOverlay = SHARED_COVER_CONTROL_Z_INDEX,
            ),
        )
    }
}

// Why: no shared element, as one placed in a bar's title sticks where it was (CMP-10888); the big name is the shared one.
@Composable
private fun BoxScope.CoverBarTitle(
    state: BookDetailsUiState.Success,
    scrollState: BookCoverScrollState,
    modifier: Modifier = Modifier,
) {
    val isShown by remember(scrollState) { derivedStateOf { scrollState.barTitleAlpha > 0f } }
    if (!isShown) return
    Column(
        modifier = modifier
            .align(Alignment.TopStart)
            .graphicsLayer {
                alpha = scrollState.barTitleAlpha
                translationY = (1f - scrollState.barTitleAlpha) * titleShift.toPx()
            },
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = state.id.getBookName(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // Why: with large text the bar has room for one line, and the name is the one that matters.
        if (LocalDensity.current.fontScale <= MAX_FONT_SCALE_FOR_COUNT) {
            Text(
                text = readChaptersText(state),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun Modifier.coverBounds(scrollState: BookCoverScrollState): Modifier = layout { measurable, constraints ->
    val bounds = scrollState.getCoverBounds()
    val placeable = measurable.measure(
        Constraints.fixed(
            width = bounds.width.roundToInt(),
            height = bounds.height.roundToInt(),
        ),
    )
    layout(
        width = constraints.maxWidth,
        height = constraints.maxHeight,
    ) {
        placeable.placeRelative(
            x = bounds.left.roundToInt(),
            y = bounds.top.roundToInt(),
        )
    }
}

// Why: the art can have any color behind the status bar, so a shade keeps the light icons readable over all of it.
private fun Modifier.statusBarShade(
    scrollState: BookCoverScrollState,
    statusBarHeight: Dp,
): Modifier = drawWithContent {
    drawContent()
    val height = statusBarHeight.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.Black.copy(alpha = STATUS_BAR_SHADE_ALPHA),
                1f / STATUS_BAR_SHADE_REACH to Color.Black.copy(alpha = STATUS_BAR_SHADE_ALPHA / 2),
                1f to Color.Transparent,
            ),
            endY = height * STATUS_BAR_SHADE_REACH,
        ),
        alpha = 1f - scrollState.fold,
    )
}

private fun Modifier.buttonGround(
    scrollState: BookCoverScrollState,
    color: Color,
): Modifier = drawBehind {
    drawCircle(
        color = color,
        radius = buttonRadius.toPx(),
        alpha = BUTTON_GROUND_ALPHA * (1f - scrollState.fold),
    )
}
