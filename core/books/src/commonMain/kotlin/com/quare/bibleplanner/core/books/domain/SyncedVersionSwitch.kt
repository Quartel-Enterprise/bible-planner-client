package com.quare.bibleplanner.core.books.domain

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity

/*
 * Why: the one rule of when this device moves to the version picked on another one, for the switch and for the mark of
 * a version still waiting. A version this device has a copy of, or is downloading, stays until the new one is
 * downloaded, even when the server no longer lists it. One this device doesn't know, such as one only a newer app has,
 * is never selected. The id returned is the stored one, since texts and annotations are looked up with its exact case.
 */
internal fun List<BibleVersionEntity>.findVersionToSwitchTo(
    syncedVersionId: String,
    selectedVersionId: String,
): String? {
    val synced = findVersion(syncedVersionId) ?: return null
    val selectedStatus = findVersion(selectedVersionId)?.status ?: DownloadStatus.NOT_STARTED
    val canSwitch = synced.status == DownloadStatus.DONE || selectedStatus == DownloadStatus.NOT_STARTED
    return synced.id.takeIf { canSwitch }
}

private fun List<BibleVersionEntity>.findVersion(versionId: String): BibleVersionEntity? = find { version ->
    version.id.equals(
        other = versionId,
        ignoreCase = true,
    )
}
