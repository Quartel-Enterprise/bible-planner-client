package com.quare.bibleplanner

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/*
 * Why: called from Swift, through onOpenURL and the Darwin notifications, for the Live Activity
 * Pause/Resume/Cancel buttons; the action strings must match the deep links the widget sends.
 */
fun handleDownloadAction(
    action: String,
    versionId: String,
) {
    // Why: the Live Activity of an earlier run can send its buttons before Koin starts at launch.
    val facade = KoinPlatform.getKoinOrNull()?.get<BibleVersionDownloaderFacade>() ?: return
    CoroutineScope(Dispatchers.Default + SupervisorJob()).launch {
        when (action) {
            "pause" -> facade.pauseDownload(versionId)
            "resume" -> facade.downloadVersion(versionId)
            "cancel" -> facade.deleteDownload(versionId)
        }
    }
}
