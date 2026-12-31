@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.chapterlistening.data.service.BrowserEpisodeVolume
import org.koin.mp.KoinPlatform

/*
 * Why: the volume is the web player's alone (the other platforms use the system's), so React keeps it on the device
 * and hands it to the browser's audio here. level goes from 0 to 1.
 */
fun setEpisodeVolume(
    level: Double,
    isMuted: Boolean,
) {
    KoinPlatform.getKoin().get<BrowserEpisodeVolume>().set(
        level = level,
        isMuted = isMuted,
    )
}
