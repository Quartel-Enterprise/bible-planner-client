package com.quare.bibleplanner.core.chapterlistening.data.service

/*
 * Why: the watch page's own volume, from 0 to 1, which the browser player applies to episodes alone: a chapter has no
 * volume control, so a muted episode must not leave it silent.
 */
class BrowserEpisodeVolume {
    var level: Double = 1.0
        private set
    var isMuted: Boolean = false
        private set

    internal var onChange: () -> Unit = {}

    fun set(
        level: Double,
        isMuted: Boolean,
    ) {
        this.level = level.coerceIn(0.0, 1.0)
        this.isMuted = isMuted
        onChange()
    }
}
