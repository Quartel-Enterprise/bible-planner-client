package com.quare.bibleplanner

import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkOpener
import org.koin.mp.KoinPlatform

/*
 * Why: called from Swift, by the iPhone's and the Mac's onOpenURL, for a universal link to www.bibleplanner.app. True
 * when it is an episode's share link, which this opens, so Swift hands it to nothing else.
 */
fun openEpisodeShareLink(url: String): Boolean {
    val koin = KoinPlatform.getKoinOrNull() ?: return false
    return koin.get<EpisodeShareLinkOpener>().open(url)
}
