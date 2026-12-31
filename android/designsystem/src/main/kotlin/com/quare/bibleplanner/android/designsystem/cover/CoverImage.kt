package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.rememberLottieAnimatable
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

private val fullColorDuration = 2.seconds

/*
 * Why: a cover as docs/cover-format.md of bible-planner-media asks: the grey copy, and over it the colored one cut from
 * the bottom at the share read. It fills the size it is given, cut from the top when that is wider than the drawing,
 * and says nothing to a screen reader, as the name beside it does. isMoving is false where the animations are off, the
 * system asks for less motion or the cover is too small: the finale's still then shows at once. isPaused holds the frame
 * a moving cover is at, for one that is only out of the way for now; the finale plays on, as it is never half seen.
 * isAtFileFrameRate draws the 30 frames a second of the file instead of one for each of the screen's, for half the work
 * or less where many small covers play together. initialReadShare is where the color rises from the first time, for a
 * cover that opens with its last chapter already read.
 */
@Composable
fun CoverImage(
    compositions: CoverCompositions,
    readShare: Float,
    segment: CoverSegment,
    isMoving: Boolean,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    isAtFileFrameRate: Boolean = false,
    initialReadShare: Float = readShare,
    onFinaleEnd: () -> Unit = {},
) {
    val composition = compositions.colored
    val animatable = rememberLottieAnimatable()
    // Why: the share last drawn outlives the screen, so a chapter read in the book raises the color back in the list.
    var drawnShare by rememberSaveable { mutableFloatStateOf(if (isMoving) initialReadShare else readShare) }
    val coloredShare = remember { Animatable(drawnShare) }
    val currentOnFinaleEnd by rememberUpdatedState(onFinaleEnd)
    LaunchedEffect(readShare, isMoving) {
        if (isMoving) {
            coloredShare.animateTo(
                targetValue = readShare,
                animationSpec = tween(
                    durationMillis = (abs(readShare - coloredShare.value) * fullColorDuration.inWholeMilliseconds)
                        .roundToInt(),
                    easing = LinearEasing,
                ),
            )
        } else {
            coloredShare.snapTo(readShare)
        }
        // Why: saved once drawn, so a cover left while its color rose rises again when it comes back.
        drawnShare = readShare
    }
    // Why: a book unmarked as a whole keeps moving until its color is gone.
    val isUnread by remember(readShare) { derivedStateOf { readShare <= 0f && coloredShare.value <= 0f } }
    val isResting = isUnread || (isPaused && segment != CoverSegment.FINALE)
    LaunchedEffect(composition, segment, isMoving, isResting) {
        when {
            !isMoving -> {
                animatable.showStill(
                    composition = composition,
                    segment = segment,
                )
                if (segment == CoverSegment.FINALE) currentOnFinaleEnd()
            }

            isResting -> animatable.restIn(
                composition = composition,
                segment = segment,
            )

            segment == CoverSegment.FINALE -> {
                animatable.playFinale(composition) { snapshotFlow { coloredShare.value }.first { it >= 1f } }
                currentOnFinaleEnd()
                animatable.repeatSegment(
                    composition = composition,
                    segment = CoverSegment.FINISHED,
                )
            }

            else -> animatable.repeatSegment(
                composition = composition,
                segment = segment,
            )
        }
    }
    // Why: a finale about to play starts from the loop, so its first frame must not give away the end of it.
    val firstSegment = if (isMoving && segment == CoverSegment.FINALE) CoverSegment.LOOP else segment
    // Why: derived, so between two frames of the file nothing is drawn again.
    val progress by remember(composition, firstSegment, isAtFileFrameRate) {
        derivedStateOf {
            when {
                // Why: the effects start a frame late, and a finished book must not lack its finale until then.
                animatable.composition == null -> composition.stillProgressOf(firstSegment)

                isAtFileFrameRate -> composition.toFileFrameProgress(animatable.progress)

                else -> animatable.progress
            }
        }
    }
    val coloredArea = remember { Path() }
    Box(
        modifier = modifier
            .clearAndSetSemantics {}
            // Why: drawn once into a texture, a still cover costs nothing more as its list scrolls.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        compositions.grey?.let { grey ->
            CoverLayerImage(
                composition = grey,
                getProgress = { progress },
                modifier = Modifier.drawWithContent {
                    if (coloredShare.value < 1f) {
                        val greyBottom = getGreyBottom(
                            height = size.height,
                            coloredShare = coloredShare.value,
                        )
                        clipRect(bottom = greyBottom) { this@drawWithContent.drawContent() }
                    }
                },
            )
        }
        CoverLayerImage(
            composition = composition,
            getProgress = { progress },
            modifier = Modifier.drawWithContent {
                val share = coloredShare.value
                if (share >= 1f || compositions.grey == null) {
                    drawContent()
                } else if (share > 0f) {
                    coloredArea.setColoredArea(
                        size = size,
                        coloredShare = share,
                    )
                    clipPath(coloredArea) { this@drawWithContent.drawContent() }
                }
            },
        )
    }
}

@Composable
private fun BoxScope.CoverLayerImage(
    composition: LottieComposition,
    getProgress: () -> Float,
    modifier: Modifier,
) {
    LottieAnimation(
        composition = composition,
        progress = getProgress,
        modifier = modifier.matchParentSize(),
        alignment = Alignment.BottomCenter,
        contentScale = ContentScale.Crop,
    )
}
