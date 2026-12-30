package com.quare.bibleplanner.core.verseannotations.data.sync

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.room.dao.VerseNoteDao
import com.quare.bibleplanner.core.sync.domain.FetchedSnapshot
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the rows travel with the notes' own synchronizer; this one only carries the files they name, on its own backoff,
 * so a drawing that won't upload never holds back the notes.
 */
internal class NoteDrawingSynchronizer(
    private val verseNoteDao: VerseNoteDao,
    private val fileStore: NoteDrawingFileStore,
    private val transfer: NoteDrawingTransfer,
    private val requests: NoteDrawingSyncRequests,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
) : Synchronizer {
    private val logger = Logger.withTag("NoteDrawingSync")
    private val initialBackoff: Duration = 2.seconds
    private val maxBackoff: Duration = 60.seconds

    // Why: a drawing made while logged out already waits in its file, so there is nothing to mark.
    override suspend fun seed(now: Long) {
    }

    override suspend fun runPushLoop() {
        networkConnectivityObserver
            .observe()
            .distinctUntilChanged()
            .collectLatest { isOnline -> if (isOnline) reconcileOnChanges() }
    }

    // Why: a change waits for the pass under way, or opening another note would cut an upload short every time.
    private suspend fun reconcileOnChanges() {
        coroutineScope {
            val wakeUps = Channel<Unit>(Channel.CONFLATED)
            launch {
                combine(
                    verseNoteDao.getNoteDrawingStatesFlow().distinctUntilChanged(),
                    requests.downloadCount,
                    requests.removalCount,
                ) { _, _, _ -> }.collect { wakeUps.send(Unit) }
            }
            for (wakeUp in wakeUps) {
                reconcileWithRetries(wakeUps)
            }
        }
    }

    // Why: a failure propagates, so a logout stops before it erases a drawing the account doesn't have yet.
    override suspend fun pushPendingOnce() {
        val userId = getAuthenticatedUserId() ?: return
        // Why: the removals don't depend on the uploads, so one that fails lets them go before it is reported.
        val uploaded = suspendRunCatching { transfer.uploadPending(userId) }
        transfer.removePending(userId)
        uploaded.getOrThrow()
    }

    // Why: the notes' synchronizer brings the rows, and the loop above reacts to them.
    override suspend fun observeRealtime() {
        awaitCancellation()
    }

    override suspend fun fetchSnapshot(): FetchedSnapshot = FetchedSnapshot { _ -> }

    override suspend fun clearLocal() {
        requests.clearNotes()
        fileStore.deleteAll()
    }

    /*
     * Why: a drawing its own device hasn't uploaded yet may stay missing for days, so a download gives up after a few
     * tries and waits for the next change; an upload or a removal is this device's debt and goes on. A change ends the
     * wait between tries and starts the count again.
     */
    private suspend fun reconcileWithRetries(wakeUps: ReceiveChannel<Unit>) {
        var backoff = initialBackoff
        var attempts = 0
        while (true) {
            val userId = getAuthenticatedUserId() ?: return
            attempts++
            val pushed = suspendRunCatching {
                transfer.deleteOutdatedFiles()
                pushPendingOnce()
            }.onFailure { error -> logger.e(error) { "Failed to push the note drawings; retrying in $backoff" } }
            val isDownloadOver = suspendRunCatching { transfer.downloadMissing(userId) }.getOrDefault(false) ||
                attempts >= MAX_DOWNLOAD_ATTEMPTS
            if (pushed.isSuccess && isDownloadOver) return
            val isWokenUp = withTimeoutOrNull(backoff) { wakeUps.receive() } != null
            if (isWokenUp) {
                backoff = initialBackoff
                attempts = 0
            } else {
                backoff = (backoff * BACKOFF_FACTOR).coerceAtMost(maxBackoff)
            }
        }
    }

    private companion object {
        const val BACKOFF_FACTOR = 2
        const val MAX_DOWNLOAD_ATTEMPTS = 6
    }
}
