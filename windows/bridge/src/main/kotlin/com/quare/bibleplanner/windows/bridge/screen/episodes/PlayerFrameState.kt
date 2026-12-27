package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

/*
 * Why: what the page draws at one instant, ten times a second, apart from the page's state so the transcript and the
 * series don't cross with each. sleepTimerSeconds is null while nothing counts down.
 */
@Serializable
internal data class PlayerFrameState(
    val positionSeconds: Double,
    val scenes: List<StageSceneState>,
    val elements: List<StageElementState>,
    val subtitle: StageSubtitleState?,
    val speakerName: String?,
    val lineNumber: Int?,
    val partIndex: Int?,
    val sleepTimerSeconds: Long?,
    val shareLinkAtPosition: String?,
)
