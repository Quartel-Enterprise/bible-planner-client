package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.android.designsystem.player.LocalKeySkipRun
import com.quare.bibleplanner.android.designsystem.player.SkipBubble
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlin.time.DurationUnit

private const val TRACK_ALPHA = 0.3f
private val touchHeight = 24.dp
private val thinTrackHeight = 3.dp
private val expandedTrackHeight = 4.dp
private val thumbRadius = 7.dp

/*
 * Why: the bar on the stage's bottom edge, thin while the controls are hidden and with a thumb while they show; it
 * seeks only then, so a tap near the edge of the picture shows the controls instead. The bar follows a drag until the
 * person lets go, so the playback ticks don't pull it back, and onScrub tells the stage where the drag is (null once
 * it ends), so the time over the stage follows it too. The track rises while the thumb shows, so the whole thumb fits
 * inside the stage, which clips what goes past its edges, and is easy to see and grab. A key's skip shows its seconds
 * in the thumb's place.
 */
@Composable
internal fun EpisodeStageProgressBar(
    state: EpisodePlayerUiState.Loaded,
    isExpanded: Boolean,
    hasRoomBelow: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onScrub: (Float?) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: a drag belongs to the episode it began on, so the next episode starts with the bar at its own position.
    var draggedFraction by remember(state.bookId, state.episodeNumber) { mutableStateOf<Float?>(null) }
    val durationSeconds = state.duration
        .toDouble(DurationUnit.SECONDS)
        .toFloat()
        .coerceAtLeast(1f)
    val positionFraction = (state.position.toDouble(DurationUnit.SECONDS).toFloat() / durationSeconds).coerceIn(0f, 1f)
    val fraction = (draggedFraction ?: positionFraction).coerceIn(0f, 1f)
    val currentDuration by rememberUpdatedState(durationSeconds)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentOnScrub by rememberUpdatedState(onScrub)
    val seekTo = { value: Float -> currentOnEvent(EpisodePlayerUiEvent.OnSeek((value * currentDuration).toDouble())) }
    // Why: a drag cut short (another episode, the controls hiding) ends without its gesture's own end, so it ends here.
    DisposableEffect(state.bookId, state.episodeNumber, isExpanded) {
        onDispose {
            if (draggedFraction != null) {
                draggedFraction = null
                currentOnScrub(null)
            }
        }
    }
    val positionLabel = stringResource(R.string.episode_player_position)
    val valueLabel = stringResource(
        R.string.episode_player_time,
        (state.duration * fraction.toDouble()).toClockText(),
        state.duration.toClockText(),
    )
    val gestures = if (isExpanded) {
        Modifier
            .pointerInput(state.bookId, state.episodeNumber) {
                detectTapGestures { offset ->
                    fractionOf(
                        x = offset.x,
                        width = size.width,
                    )?.let(seekTo)
                }
            }.pointerInput(state.bookId, state.episodeNumber) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        draggedFraction = fractionOf(
                            x = offset.x,
                            width = size.width,
                        )
                        currentOnScrub(draggedFraction)
                    },
                    onDragEnd = {
                        draggedFraction?.let(seekTo)
                        draggedFraction = null
                        currentOnScrub(null)
                    },
                    onDragCancel = {
                        draggedFraction = null
                        currentOnScrub(null)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        draggedFraction = fractionOf(
                            x = change.position.x,
                            width = size.width,
                        )
                        currentOnScrub(draggedFraction)
                    },
                )
            }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .then(gestures)
            .semantics {
                contentDescription = positionLabel
                stateDescription = valueLabel
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = fraction * durationSeconds,
                    range = 0f..durationSeconds,
                )
                setProgress { targetSeconds ->
                    onEvent(EpisodePlayerUiEvent.OnSeek(targetSeconds.coerceIn(0f, durationSeconds).toDouble()))
                    true
                }
            },
        contentAlignment = Alignment.BottomStart,
    ) {
        Canvas(
            modifier = Modifier
                .padding(bottom = if (isExpanded) thumbRadius - expandedTrackHeight / 2 else 0.dp)
                .fillMaxWidth()
                .height(if (isExpanded) expandedTrackHeight else thinTrackHeight),
        ) {
            val trackHeight = size.height
            drawRect(
                color = onStage.copy(alpha = TRACK_ALPHA),
                topLeft = Offset.Zero,
                size = Size(
                    width = size.width,
                    height = trackHeight,
                ),
            )
            drawRect(
                color = stagePrimary,
                topLeft = Offset.Zero,
                size = Size(
                    width = size.width * fraction,
                    height = trackHeight,
                ),
            )
            if (isExpanded) {
                drawRoundRect(
                    color = stagePrimary,
                    topLeft = Offset(
                        x = (size.width * fraction - thumbRadius.toPx())
                            .coerceIn(0f, (size.width - thumbRadius.toPx() * 2).coerceAtLeast(0f)),
                        y = trackHeight / 2 - thumbRadius.toPx(),
                    ),
                    size = Size(
                        width = thumbRadius.toPx() * 2,
                        height = thumbRadius.toPx() * 2,
                    ),
                    cornerRadius = CornerRadius(thumbRadius.toPx()),
                )
            }
        }
        // Why: lifted off the stage's edge, which clips what goes past it, the bubble sits right on the track.
        val bubbleDrop = if (isExpanded) 4.dp else 9.dp
        LocalKeySkipRun.current?.let { run ->
            SkipBubble(
                /*
                 * Why: large text makes it taller than the bar, and then it grows over the picture rather than lose its
                 * edges.
                 */
                modifier = Modifier
                    .wrapContentHeight(
                        align = Alignment.Bottom,
                        unbounded = true,
                    ).offset(y = if (hasRoomBelow) bubbleDrop else 0.dp),
                run = run,
                fraction = fraction,
                containerColor = stagePrimary,
                contentColor = onStagePrimary,
            )
        }
    }
}

// Why: a bar not measured yet has no width to divide by, and a touch past either end is that end.
private fun fractionOf(
    x: Float,
    width: Int,
): Float? = if (width > 0) (x / width).coerceIn(0f, 1f) else null
