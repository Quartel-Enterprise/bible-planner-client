package com.quare.bibleplanner.windows.bridge.screen.audio

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Why: what Windows' player is asked to do. Times are in milliseconds, and take counts every start, seek, pause and
 * speed, which the app repeats in what it reports, so a position from before one is told apart.
 */
@Serializable
internal sealed interface AudioCommand {
    // Why: file for a chapter on this device, url for an episode that streams; the other one is null.
    @Serializable
    @SerialName("play")
    data class Play(
        val playbackId: Int,
        val take: Int,
        val file: String?,
        val url: String?,
        val position: Long,
        val speed: Float,
    ) : AudioCommand

    @Serializable
    @SerialName("seek")
    data class Seek(
        val take: Int,
        val position: Long,
    ) : AudioCommand

    @Serializable
    @SerialName("setSpeed")
    data class SetSpeed(
        val take: Int,
        val speed: Float,
    ) : AudioCommand

    @Serializable
    @SerialName("pause")
    data class Pause(
        val take: Int,
    ) : AudioCommand

    @Serializable
    @SerialName("release")
    data object Release : AudioCommand

    /*
     * Why: for Windows' own media controls. canSkip is true for an episode, whose buttons go back and forth in time.
     * artworkKey names the picture, whose address changes with each renewed grant.
     */
    @Serializable
    @SerialName("show")
    data class Show(
        val title: String,
        val subtitle: String,
        val artworkUrl: String?,
        val artworkKey: String?,
        val canSkip: Boolean,
        val elapsed: Long,
        val total: Long,
        val isLoaded: Boolean,
        val isPlaying: Boolean,
    ) : AudioCommand

    @Serializable
    @SerialName("hide")
    data object Hide : AudioCommand
}
