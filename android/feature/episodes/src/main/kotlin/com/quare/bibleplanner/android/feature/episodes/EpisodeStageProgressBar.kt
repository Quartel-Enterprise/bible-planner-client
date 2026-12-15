package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
 * person lets go, so the playback ticks don't pull it back.
 */
@Composable
internal fun EpisodeStageProgressBar(
    state: EpisodePlayerUiState.Loaded,
    isExpanded: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onScrubbingChange: (Boolean) -> Unit,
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
    val seekTo = { value: Float -> onEvent(EpisodePlayerUiEvent.OnSeek((value * durationSeconds).toDouble())) }
    val positionLabel = stringResource(R.string.episode_player_position)
    val valueLabel = stringResource(
        R.string.episode_player_time,
        state.position.toClockText(),
        state.duration.toClockText(),
    )
    val gestures = if (isExpanded) {
        Modifier
            .pointerInput(durationSeconds) {
                detectTapGestures { offset -> seekTo(offset.x / size.width) }
            }.pointerInput(durationSeconds) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        draggedFraction = offset.x / size.width
                        onScrubbingChange(true)
                    },
                    onDragEnd = {
                        draggedFraction?.let(seekTo)
                        draggedFraction = null
                        onScrubbingChange(false)
                    },
                    onDragCancel = {
                        draggedFraction = null
                        onScrubbingChange(false)
                    },
                    onHorizontalDrag = { change, _ ->
                        draggedFraction = (change.position.x / size.width).coerceIn(0f, 1f)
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
                    onEvent(EpisodePlayerUiEvent.OnSeek(targetSeconds.toDouble()))
                    true
                }
            },
        contentAlignment = Alignment.BottomStart,
    ) {
        Canvas(
            modifier = Modifier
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
                        x = size.width * fraction - thumbRadius.toPx(),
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
    }
}
