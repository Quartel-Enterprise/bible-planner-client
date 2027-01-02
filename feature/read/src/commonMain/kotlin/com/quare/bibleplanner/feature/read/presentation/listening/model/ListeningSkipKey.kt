package com.quare.bibleplanner.feature.read.presentation.listening.model

/*
 * Why: the keys that skip in the chapter's player, the same as the episode player's and a video site's, with the
 * seconds of each, back when negative. key names a key as EpisodePlayerShortcut does.
 */
enum class ListeningSkipKey(
    val key: String,
    val seconds: Int,
) {
    BACKWARD_SHORT(
        key = "left",
        seconds = -5,
    ),
    FORWARD_SHORT(
        key = "right",
        seconds = 5,
    ),
    BACKWARD(
        key = "j",
        seconds = -10,
    ),
    FORWARD(
        key = "l",
        seconds = 10,
    ),
}
