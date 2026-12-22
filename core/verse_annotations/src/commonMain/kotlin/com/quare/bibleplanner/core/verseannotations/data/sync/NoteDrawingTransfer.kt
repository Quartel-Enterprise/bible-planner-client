package com.quare.bibleplanner.core.verseannotations.data.sync

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.room.dao.VerseNoteDao
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteDrawingState
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteDrawingCodec
import com.quare.bibleplanner.core.verseannotations.data.mapper.SyncTimestampMapper
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/*
 * Why: the note's row decides everything here: a drawing goes up, comes down or is removed until the files and the
 * account's objects match what the rows say. Each step can be repeated, so an interrupted one is simply done again.
 */
internal class NoteDrawingTransfer(
    private val verseNoteDao: VerseNoteDao,
    private val fileStore: NoteDrawingFileStore,
    private val remoteStore: NoteDrawingRemoteStore,
    private val codec: NoteDrawingCodec,
    private val syncTimestampMapper: SyncTimestampMapper,
    private val requests: NoteDrawingSyncRequests,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    private val logger = Logger.withTag("NoteDrawingSync")

    // Why: a save writes the file a moment before its row, so only a file left alone for long is one nobody will claim.
    private val unclaimedFileLifetime: Duration = 1.days

    // Why: the notes' own push uploads too, and the same drawing must not go up twice at once.
    private val mutex = Mutex()

    // Why: a drawing the storage refuses must not hold back the others, so each has its try before the failure goes on.
    suspend fun uploadPending(userId: String) {
        mutex.withLock {
            val states = fetchStatesById()
            val files = fileStore.fetchFiles().filter { file ->
                file.status == NoteDrawingFileStatus.PENDING_UPLOAD && states[file.noteId]?.isDrawing(file) == true
            }
            val writableIds = fetchWritableIds(
                userId = userId,
                states = files.mapNotNull { file -> states[file.noteId] },
            )
            files
                .filter { it.noteId in writableIds }
                .map { file ->
                    suspendRunCatching {
                        upload(
                            userId = userId,
                            file = file,
                        )
                    }
                }.forEach { result -> result.getOrThrow() }
        }
    }

    suspend fun removePending(userId: String) {
        mutex.withLock {
            val states = fetchStatesById()
            val markers = fileStore.fetchFiles().filter { it.status == NoteDrawingFileStatus.PENDING_REMOVAL }
            // Why: a drawing made after the clear replaces the object, so there is nothing left to remove.
            val (outdatedMarkers, removals) = markers.partition { states[it.noteId]?.hasLiveDrawing() == true }
            outdatedMarkers.forEach { fileStore.delete(it) }
            val clearedStates = removals.mapNotNull { states[it.noteId] }
            val deletedStates = states.values.filter { it.isDeleted && it.drawingUpdatedAtEpochMillis != null }
            val writableIds = fetchWritableIds(
                userId = userId,
                states = (clearedStates + deletedStates).distinctBy { it.id },
            )
            if (writableIds.isNotEmpty()) {
                remoteStore.delete(
                    userId = userId,
                    noteIds = writableIds.toList(),
                )
            }
            removals.filter { it.noteId in writableIds }.forEach { fileStore.delete(it) }
            // Why: a deleted note that still names a drawing asks every device to remove it, until one says it is done.
            deletedStates.filter { it.id in writableIds }.forEach { state ->
                verseNoteDao.clearDeletedNoteDrawing(
                    noteId = state.id,
                    expectedUpdatedAt = state.updatedAtEpochMillis,
                )
            }
        }
    }

    // Why: returns whether every drawing arrived; one still missing is on its way from the device that made it.
    suspend fun downloadMissing(userId: String): Boolean {
        val storedFiles = fileStore.fetchFiles()
        val missingStates = fetchStatesById().values.filter { state ->
            state.hasLiveDrawing() &&
                storedFiles.none { state.isDrawing(it) } &&
                (fileStore.isPersistent || state.id in requests.noteIds.value)
        }
        val semaphore = Semaphore(MAX_PARALLEL_DOWNLOADS)
        return coroutineScope {
            missingStates
                .map { state ->
                    async {
                        semaphore.withPermit {
                            suspendRunCatching {
                                download(
                                    userId = userId,
                                    state = state,
                                )
                            }.onFailure { error ->
                                logger.w(error) { "Could not download the drawing of note ${state.id}" }
                            }.getOrDefault(false)
                        }
                    }
                }.awaitAll()
                .all { it }
        }
    }

    /*
     * Why: a drawing is written before the row that names it, so a pending file is only outdated once its row is
     * newer than it; until then it may be the one being saved. One an interrupted save left behind goes with time.
     */
    suspend fun deleteOutdatedFiles() {
        val states = fetchStatesById()
        val oldestClaimableAt =
            currentTimestampProvider.getCurrentTimestamp() - unclaimedFileLifetime.inWholeMilliseconds
        fileStore
            .fetchFiles()
            .filter { file ->
                val state = states[file.noteId]
                val isUnclaimed = file.updatedAtEpochMillis < oldestClaimableAt
                when (file.status) {
                    NoteDrawingFileStatus.PENDING_REMOVAL -> state == null && isUnclaimed

                    NoteDrawingFileStatus.STORED -> state?.isDrawing(file) != true

                    NoteDrawingFileStatus.PENDING_UPLOAD ->
                        state?.isDrawing(file) != true &&
                            (isUnclaimed || (state != null && state.updatedAtEpochMillis > file.updatedAtEpochMillis))
                }
            }.forEach { fileStore.delete(it) }
    }

    private suspend fun upload(
        userId: String,
        file: NoteDrawingFile,
    ) {
        val text = fileStore.readOrNull(file) ?: return
        remoteStore.upload(
            userId = userId,
            noteId = file.noteId,
            text = text,
        )
        fileStore.write(
            file = file.copy(status = NoteDrawingFileStatus.STORED),
            text = text,
        )
        fileStore.delete(file)
    }

    private suspend fun download(
        userId: String,
        state: VerseNoteDrawingState,
    ): Boolean {
        val drawingUpdatedAt = state.drawingUpdatedAtEpochMillis ?: return true
        val text = remoteStore.download(
            userId = userId,
            noteId = state.id,
            drawingUpdatedAtEpochMillis = drawingUpdatedAt,
        )
        if (codec.decodeUpdatedAt(text) != drawingUpdatedAt) return false
        fileStore.write(
            file = NoteDrawingFile(
                noteId = state.id,
                updatedAtEpochMillis = drawingUpdatedAt,
                status = NoteDrawingFileStatus.STORED,
            ),
            text = text,
        )
        return true
    }

    // Why: Storage has no last-write-wins of its own, so a device behind the account must not touch its objects.
    private suspend fun fetchWritableIds(
        userId: String,
        states: List<VerseNoteDrawingState>,
    ): Set<String> {
        if (states.isEmpty()) return emptySet()
        val remoteUpdatedAtById = remoteStore
            .fetchStates(
                userId = userId,
                noteIds = states.map { it.id },
            ).associate { dto -> dto.id to syncTimestampMapper.toEpochMillis(dto.updatedAt) }
        return states
            .filter { state -> (remoteUpdatedAtById[state.id] ?: Long.MIN_VALUE) <= state.updatedAtEpochMillis }
            .map { it.id }
            .toSet()
    }

    private suspend fun fetchStatesById(): Map<String, VerseNoteDrawingState> =
        verseNoteDao.getNoteDrawingStates().associateBy { it.id }

    private fun VerseNoteDrawingState.hasLiveDrawing(): Boolean = !isDeleted && drawingUpdatedAtEpochMillis != null

    private fun VerseNoteDrawingState.isDrawing(file: NoteDrawingFile): Boolean = !isDeleted &&
        file.noteId == id &&
        file.status != NoteDrawingFileStatus.PENDING_REMOVAL &&
        file.updatedAtEpochMillis == drawingUpdatedAtEpochMillis

    private companion object {
        const val MAX_PARALLEL_DOWNLOADS = 4
    }
}
