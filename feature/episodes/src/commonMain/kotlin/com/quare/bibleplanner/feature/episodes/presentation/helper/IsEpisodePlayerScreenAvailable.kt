package com.quare.bibleplanner.feature.episodes.presentation.helper

/*
 * Why: the native Android root and the SwiftUI screens draw the episode player; where no UI draws it (React, the
 * shared Compose screens) a tap on an episode keeps playing and pausing it in place instead of opening a blank page.
 */
internal fun interface IsEpisodePlayerScreenAvailable {
    operator fun invoke(): Boolean
}
