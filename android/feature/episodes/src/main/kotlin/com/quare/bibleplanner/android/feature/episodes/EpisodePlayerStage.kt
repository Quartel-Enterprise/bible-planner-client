package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel

// Why: the stage is artwork, dark in the light theme too, so its colors don't follow the color scheme.
internal val stageBackground = Color(0xFF0C0E16)
internal const val STAGE_ASPECT_RATIO = 16f / 9f
internal val onStage = Color.White
internal val onStageMuted = Color.White.copy(alpha = 0.72f)
internal val stageAccent = Color(0xFFFFD700)
internal val stagePrimary = Color(0xFFB8C3FF)
internal val onStagePrimary = Color(0xFF002388)
internal val stagePro = Color(0xFFFFB68E)
internal val stageMuted = Color(0xFFC4C5D7)
internal val stageSurface = Color(0xFF11131B)
private val subtitleBackground = Color.Black.copy(alpha = 0.62f)
private val chipBackground = Color.Black.copy(alpha = 0.45f)
private const val KEN_BURNS_ZOOM = 0.12f
private const val PAN_SHIFT = 0.04f
private const val FRAME_TICK_MILLIS = 100
private const val SCENE_FADE_MILLIS = 600

/*
 * Why: the picture alone (scenes, elements, speaker and subtitle); the watch stage draws its controls and its states
 * over it. overlayModifier pads what sits over the picture (a full screen stage keeps it off the cutout and the bars).
 */
@Composable
internal fun EpisodeStageDisplay(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    overlayModifier: Modifier = Modifier,
    areCaptionsShown: Boolean = true,
    isPictureOnly: Boolean = false,
) {
    // Why: clipped as a whole, so the elements and the subtitle over the picture never draw past the stage either.
    Box(modifier = modifier.clipToBounds()) {
        EpisodeStageImage(
            scenes = state.frame?.scenes.orEmpty(),
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(overlayModifier),
        ) {
            // Why: a card over the stage (the end, a failure) reads alone, without the scene's words behind it.
            if (isPictureOnly) return@Box
            state.frame?.elements?.let { elements ->
                StageElementsColumn(
                    elements = elements,
                    onReferenceClick = { reference -> onEvent(EpisodePlayerUiEvent.OnReferenceClick(reference)) },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            state.speakerName?.takeIf { areCaptionsShown }?.let { name ->
                SpeakerChip(
                    name = name,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                )
            }
            state.subtitle?.takeIf { areCaptionsShown }?.let { subtitle ->
                StageSubtitleText(
                    subtitle = subtitle,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 14.dp,
                        ),
                )
            }
        }
    }
}

// Why: the scenes alone, as the watch page's stage and the mini player's video both play them.
@Composable
internal fun EpisodeStageImage(
    scenes: List<ActiveSceneModel>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clipToBounds()
            .background(stageBackground),
    ) {
        scenes.forEach { scene ->
            // Why: keyed without the grant, so a renewed grant on the same picture doesn't fade it in again.
            key(scene.scene.imageCacheKey, scene.scene.fromSeconds) {
                StageSceneImage(scene = scene)
            }
        }
        StageVignetteBox()
    }
}

/*
 * Why: a scene fades in over the one before it, which the timeline keeps on for a moment, so the two cross-fade;
 * the slow zoom or pan follows the scene's progress, eased between the ViewModel's ticks.
 */
@Composable
private fun BoxScope.StageSceneImage(scene: ActiveSceneModel) {
    val context = LocalContext.current
    val url = scene.scene.imageUrl
    val cacheKey = scene.scene.imageCacheKey
    val request = remember(url) {
        ImageRequest
            .Builder(context)
            .data(url)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .build()
    }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(SCENE_FADE_MILLIS),
        )
    }
    val progress by animateFloatAsState(
        targetValue = scene.progress.toFloat(),
        animationSpec = tween(
            durationMillis = FRAME_TICK_MILLIS,
            easing = LinearEasing,
        ),
    )
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer {
                this.alpha = alpha.value
                val zoom = when (scene.scene.motion) {
                    SceneMotionModel.ZOOM_IN -> 1f + KEN_BURNS_ZOOM * progress
                    SceneMotionModel.ZOOM_OUT -> 1f + KEN_BURNS_ZOOM * (1f - progress)
                    SceneMotionModel.PAN -> 1f + KEN_BURNS_ZOOM
                }
                scaleX = zoom
                scaleY = zoom
                if (scene.scene.motion == SceneMotionModel.PAN) {
                    translationX = size.width * PAN_SHIFT * (2f * progress - 1f)
                }
            },
    )
}

@Composable
private fun BoxScope.StageVignetteBox() {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.radialGradient(
                    0.55f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.55f),
                ),
            ),
    )
}

@Composable
private fun SpeakerChip(
    name: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(
                color = chipBackground,
                shape = RoundedCornerShape(50),
            ).padding(
                horizontal = 10.dp,
                vertical = 4.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = stageAccent,
            modifier = Modifier.size(16.dp),
        )
        // Why: the chip shows only the name, as the wave beside it already says who speaks; a screen reader says so.
        val speakingLabel = stringResource(
            R.string.episode_player_speaking,
            name,
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = onStage,
            modifier = Modifier.semantics { contentDescription = speakingLabel },
        )
    }
}

@Composable
private fun StageSubtitleText(
    subtitle: EpisodeSubtitleUiModel,
    modifier: Modifier = Modifier,
) {
    val speakerLabel = subtitle.speakerName?.let { name ->
        stringResource(
            R.string.episode_player_subtitle_speaker,
            name,
        )
    }
    Text(
        text = buildAnnotatedString {
            speakerLabel?.let { label ->
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(label) }
                append(" ")
            }
            append(subtitle.text)
        },
        modifier = modifier
            .background(
                color = subtitleBackground,
                shape = RoundedCornerShape(6.dp),
            ).padding(
                horizontal = 10.dp,
                vertical = 4.dp,
            ),
        style = MaterialTheme.typography.bodyMedium,
        color = onStage,
        textAlign = TextAlign.Center,
    )
}
