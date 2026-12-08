package com.quare.bibleplanner.feature.episodes.presentation.helper

/*
 * Why: only the native Android root draws the episode player so far; where no UI draws it (SwiftUI, React, the
 * shared Compose screens) a tap on an episode keeps playing and pausing it in place instead of opening a blank page.
 */
internal fun interface IsEpisodePlayerScreenAvailable {
    operator fun invoke(): Boolean
}
