package com.quare.bibleplanner.android.feature.episodes

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.roundToIntRect
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import com.quare.bibleplanner.android.designsystem.layout.rememberIsInPictureInPicture
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePictureInPictureControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlin.time.Duration.Companion.milliseconds
import android.graphics.Rect as AndroidRect

private const val ACTION_CONTROL = "com.quare.bibleplanner.episodes.PIP_CONTROL"
private const val EXTRA_CONTROL = "control"
private const val STAGE_WIDTH_RATIO = 16
private const val STAGE_HEIGHT_RATIO = 9
private val stageSettleTime = 250.milliseconds

// Why: the watch page whose settings the window last took; the activity is the app's one window.
private class WindowSettingsOwner {
    var params: PictureInPictureParams? = null

    companion object {
        var current: WindowSettingsOwner? = null
    }
}

/*
 * Why: leaving the app while a video plays on the watch page keeps it playing in the system's Picture-in-Picture
 * window, as YouTube does: the window enters by itself (Android 12+, or on the leave hint before), with back 10 s,
 * play/pause and, for an episode the person can play, the next one. Audio only, a paused or loading episode and a
 * device without Picture-in-Picture leave the app as before, the audio going on with its notification. Returns whether
 * the activity is in the window now, for the page to draw only its stage.
 */
@OptIn(FlowPreview::class)
@Composable
internal fun rememberEpisodePictureInPicture(
    state: EpisodePlayerUiState,
    getStageBounds: () -> Rect,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
): Boolean {
    val activity = LocalActivity.current as? ComponentActivity ?: return false
    val isSupported = remember(activity) {
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    if (!isSupported) return false
    val isInPictureInPicture = rememberIsInPictureInPicture()
    val currentOnEvent by rememberUpdatedState(onEvent)
    val loaded = state as? EpisodePlayerUiState.Loaded
    val isPlaying = loaded?.status == EpisodePlayerStatus.PLAYING
    // Why: a sheet over the page would show in the small window over the video.
    val isEligible = isPlaying && loaded?.isAudioOnly == false && loaded.openSheet == null
    val hasPlayableNext = loaded?.nextEpisode?.isLocked == false
    // Why: the page recomposes ten times a second, while the window's settings only change with these.
    val actions = remember(isPlaying, hasPlayableNext) {
        createActions(
            context = activity,
            isPlaying = isPlaying,
            hasPlayableNext = hasPlayableNext,
        )
    }
    val currentGetStageBounds by rememberUpdatedState(getStageBounds)
    val currentIsEligible by rememberUpdatedState(isEligible)
    val owner = remember { WindowSettingsOwner() }
    /*
     * Why: the stage's bounds move with every frame of a scroll, so they are read here rather than recompose the page,
     * and only once they settle do they reach the system, whose settings are a call to another process.
     */
    LaunchedEffect(isEligible, actions) {
        val apply = { sourceRect: AndroidRect? ->
            val params = createParams(
                sourceRect = sourceRect,
                isAutoEnterEnabled = isEligible,
                actions = actions,
            )
            owner.params = params
            WindowSettingsOwner.current = owner
            activity.setPictureInPictureParams(params)
        }
        apply(currentGetStageBounds().toSourceRect())
        snapshotFlow { currentGetStageBounds().toSourceRect() }
            .drop(1)
            .debounce(stageSettleTime)
            .collect { sourceRect -> apply(sourceRect) }
    }
    DisposableEffect(activity) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                val control = EpisodePictureInPictureControl.entries
                    .getOrNull(intent.getIntExtra(EXTRA_CONTROL, -1)) ?: return
                currentOnEvent(EpisodePlayerUiEvent.OnPictureInPictureControlClick(control))
            }
        }
        ContextCompat.registerReceiver(
            activity,
            receiver,
            IntentFilter(ACTION_CONTROL),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val modeListener = Consumer<PictureInPictureModeChangedInfo> { info ->
            // Why: a closed window leaves the activity stopped, while an expanded one brings it back to the front.
            val isDismissed = !info.isInPictureInPictureMode &&
                activity.lifecycle.currentState == Lifecycle.State.CREATED
            currentOnEvent(
                EpisodePlayerUiEvent.OnPictureInPictureChange(
                    isActive = info.isInPictureInPictureMode,
                    isDismissed = isDismissed,
                ),
            )
        }
        activity.addOnPictureInPictureModeChangedListener(modeListener)
        // Why: before Android 12 the window can't enter by itself, so the leave hint (home, recents) enters it.
        val leaveHintListener = Runnable {
            val params = owner.params
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && currentIsEligible && params != null) {
                activity.enterPictureInPictureMode(params)
            }
        }
        activity.addOnUserLeaveHintListener(leaveHintListener)
        onDispose {
            activity.unregisterReceiver(receiver)
            activity.removeOnPictureInPictureModeChangedListener(modeListener)
            activity.removeOnUserLeaveHintListener(leaveHintListener)
            /*
             * Why: once the watch page leaves, leaving the app no longer opens the window; but during a transition the
             * next watch page may already own the settings, which only their owner resets.
             */
            if (WindowSettingsOwner.current !== owner) return@onDispose
            WindowSettingsOwner.current = null
            activity.setPictureInPictureParams(
                createParams(
                    sourceRect = null,
                    isAutoEnterEnabled = false,
                    actions = emptyList(),
                ),
            )
        }
    }
    return isInPictureInPicture
}

// Why: whole pixels, so a stage moving by fractions (a scroll) doesn't send the window new settings each frame.
private fun Rect.toSourceRect(): AndroidRect? = takeUnless { it.isEmpty }?.roundToIntRect()?.toAndroidRect()

/*
 * Why: the small window resizes the activity, and the page under it would lay itself out again for that size (a 16:9
 * window reads as a phone on its side, which goes full screen), losing its layout's state and moving its stage. It
 * keeps the size it had, from its top start corner, so expanding the window finds it as it was.
 */
@Composable
internal fun Modifier.keepPageSizeInPictureInPicture(isInPictureInPicture: Boolean): Modifier {
    var pageSize by remember { mutableStateOf(IntSize.Zero) }
    return if (isInPictureInPicture && pageSize != IntSize.Zero) {
        layout { measurable, constraints ->
            val placeable = measurable.measure(
                Constraints.fixed(
                    width = pageSize.width,
                    height = pageSize.height,
                ),
            )
            layout(
                width = constraints.maxWidth,
                height = constraints.maxHeight,
            ) {
                placeable.place(
                    x = 0,
                    y = 0,
                )
            }
        }
    } else {
        onSizeChanged { size -> pageSize = size }
    }
}

private fun createParams(
    sourceRect: AndroidRect?,
    isAutoEnterEnabled: Boolean,
    actions: List<RemoteAction>,
): PictureInPictureParams {
    val builder = PictureInPictureParams
        .Builder()
        .setAspectRatio(Rational(STAGE_WIDTH_RATIO, STAGE_HEIGHT_RATIO))
        .setActions(actions)
    sourceRect?.let(builder::setSourceRectHint)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder
            .setAutoEnterEnabled(isAutoEnterEnabled)
            .setSeamlessResizeEnabled(false)
    }
    return builder.build()
}

// Why: a locked next episode would open the paywall inside the small window, so the window offers none.
private fun createActions(
    context: Context,
    isPlaying: Boolean,
    hasPlayableNext: Boolean,
): List<RemoteAction> = listOfNotNull(
    context.createAction(
        control = EpisodePictureInPictureControl.SKIP_BACKWARD,
        iconRes = R.drawable.episode_pip_rewind,
        titleRes = R.string.episode_player_skip_backward,
    ),
    context.createAction(
        control = EpisodePictureInPictureControl.PLAY_PAUSE,
        iconRes = if (isPlaying) R.drawable.episode_pip_pause else R.drawable.episode_pip_play,
        titleRes = if (isPlaying) R.string.episode_player_pause else R.string.episode_player_play,
    ),
    context
        .createAction(
            control = EpisodePictureInPictureControl.NEXT,
            iconRes = R.drawable.episode_pip_next,
            titleRes = R.string.episode_player_next_episode,
        ).takeIf { hasPlayableNext },
)

private fun Context.createAction(
    control: EpisodePictureInPictureControl,
    iconRes: Int,
    titleRes: Int,
): RemoteAction {
    val intent = Intent(ACTION_CONTROL)
        .setPackage(packageName)
        .putExtra(EXTRA_CONTROL, control.ordinal)
    val pendingIntent = PendingIntent.getBroadcast(
        this,
        control.ordinal,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val title = getString(titleRes)
    return RemoteAction(
        Icon.createWithResource(this, iconRes),
        title,
        title,
        pendingIntent,
    )
}

@Composable
internal fun EpisodePictureInPictureStageBox(state: EpisodePlayerUiState) {
    val scenes = (state as? EpisodePlayerUiState.Loaded)
        ?.frame
        ?.scenes
        .orEmpty()
    EpisodeStageImage(
        scenes = scenes,
        modifier = Modifier.fillMaxSize(),
    )
}
