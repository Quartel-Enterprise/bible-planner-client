package com.quare.bibleplanner.android.designsystem.cover

import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimatable
import com.airbnb.lottie.compose.LottieClipSpec
import com.airbnb.lottie.compose.LottieConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val MAX_LOOP_SPEED = 4f
private const val FRAME_ROUNDING = 0.01f
private val maxTimeToLoopEnd = 2.seconds

/*
 * Why: the segments touch, so each one goes on from the frame the cover is at when that frame is its own: a finale that
 * ended, or a screen that recomposed, never jumps back to a start.
 */
internal suspend fun LottieAnimatable.repeatSegment(
    composition: LottieComposition,
    segment: CoverSegment,
) {
    playSegment(
        composition = composition,
        segment = segment,
        iterations = LottieConstants.IterateForever,
        speed = 1f,
        initialProgress = getProgressWithinOrNull(
            composition = composition,
            segment = segment,
        ) ?: composition.startProgressOf(segment),
    )
}

internal suspend fun LottieAnimatable.playFinale(
    composition: LottieComposition,
    awaitFullColor: suspend () -> Unit,
) {
    // Why: played again from the end of the book, the finale starts at once, as there is no loop to finish.
    val isLooping = progress < composition.endProgressOf(CoverSegment.LOOP)
    if (isLooping) {
        coroutineScope {
            val loop = launchLoop(
                animatable = this@playFinale,
                composition = composition,
            )
            awaitFullColor()
            loop.cancelAndJoin()
        }
        runLoopToItsEnd(composition)
    }
    playSegment(
        composition = composition,
        segment = CoverSegment.FINALE,
        iterations = 1,
        speed = 1f,
        initialProgress = composition.startProgressOf(CoverSegment.FINALE),
    )
}

internal suspend fun LottieAnimatable.showStill(
    composition: LottieComposition,
    segment: CoverSegment,
) {
    snapTo(
        composition = composition,
        progress = composition.stillProgressOf(segment),
    )
}

/*
 * Why: a book unmarked as a whole stops where it is, as a jump back to the still would show, unless that is past the
 * finale: a book not finished must not have it even in grey.
 */
internal suspend fun LottieAnimatable.restIn(
    composition: LottieComposition,
    segment: CoverSegment,
) {
    val progress = getProgressWithinOrNull(
        composition = composition,
        segment = segment,
    )
    if (progress == null) {
        showStill(
            composition = composition,
            segment = segment,
        )
    }
}

// Why: frame 0 before the finale and the first of the finished ones after it, which are the published stills too.
internal fun LottieComposition.stillProgressOf(segment: CoverSegment): Float =
    startProgressOf(if (segment == CoverSegment.LOOP) CoverSegment.LOOP else CoverSegment.FINISHED)

// Why: Lottie's own useCompositionFrameRate rounds the progress to 30 steps in all, whatever the file's length.
internal fun LottieComposition.toFileFrameProgress(progress: Float): Float =
    (floor(progress * durationFrames + FRAME_ROUNDING) / durationFrames).coerceAtMost(1f)

internal fun getSpeedToLoopEnd(remainingTime: Duration): Float = (remainingTime / maxTimeToLoopEnd)
    .toFloat()
    .coerceIn(
        minimumValue = 1f,
        maximumValue = MAX_LOOP_SPEED,
    )

private fun CoroutineScope.launchLoop(
    animatable: LottieAnimatable,
    composition: LottieComposition,
): Job = launch {
    animatable.repeatSegment(
        composition = composition,
        segment = CoverSegment.LOOP,
    )
}

// Why: what animate isn't told it keeps from the call before, so the finale would play as fast as the loop's last run.
private suspend fun LottieAnimatable.playSegment(
    composition: LottieComposition,
    segment: CoverSegment,
    iterations: Int,
    speed: Float,
    initialProgress: Float,
) {
    animate(
        composition = composition,
        iteration = 1,
        iterations = iterations,
        speed = speed,
        clipSpec = LottieClipSpec.Marker(segment.markerName),
        initialProgress = initialProgress,
    )
}

private suspend fun LottieAnimatable.runLoopToItsEnd(composition: LottieComposition) {
    val remainingProgress = composition.endProgressOf(CoverSegment.LOOP) - progress
    playSegment(
        composition = composition,
        segment = CoverSegment.LOOP,
        iterations = 1,
        speed = getSpeedToLoopEnd((remainingProgress * composition.duration).toDouble().milliseconds),
        initialProgress = progress,
    )
}

private fun LottieAnimatable.getProgressWithinOrNull(
    composition: LottieComposition,
    segment: CoverSegment,
): Float? = progress.takeIf {
    this.composition != null &&
        it >= composition.startProgressOf(segment) &&
        it < composition.endProgressOf(segment)
}

// Why: divided as LottieClipSpec.Marker does, so the bounds are the ones that are played.
private fun LottieComposition.startProgressOf(segment: CoverSegment): Float =
    getMarker(segment.markerName)?.let { it.startFrame / endFrame } ?: 0f

private fun LottieComposition.endProgressOf(segment: CoverSegment): Float =
    getMarker(segment.markerName)?.let { (it.startFrame + it.durationFrames) / endFrame } ?: 1f
