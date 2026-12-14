package com.quare.bibleplanner.feature.episodes.presentation.helper

/*
 * Why: the native Android root, the SwiftUI screens and the React app draw the episode player; where no UI draws it
 * (the JVM) a tap on an episode keeps playing and pausing it in place instead of opening a blank page.
 */
internal fun interface IsEpisodePlayerScreenAvailable {
    operator fun invoke(): Boolean
}
