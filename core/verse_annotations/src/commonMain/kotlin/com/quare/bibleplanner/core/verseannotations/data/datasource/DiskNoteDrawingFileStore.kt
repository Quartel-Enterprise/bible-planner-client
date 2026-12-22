package com.quare.bibleplanner.core.verseannotations.data.datasource

import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingDirectory
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

internal class DiskNoteDrawingFileStore(
    private val directory: NoteDrawingDirectory,
    private val dispatcher: CoroutineDispatcher,
) : NoteDrawingFileStore {
    private val mutex = Mutex()
    private val noteIdRegex = Regex("[A-Za-z0-9_-]+")

    override val isPersistent: Boolean = true

    override val revision: StateFlow<Int>
        field = MutableStateFlow(0)

    override suspend fun fetchFiles(): List<NoteDrawingFile> = onDisk {
        if (SystemFileSystem.exists(directory.path)) {
            SystemFileSystem.list(directory.path).mapNotNull { path -> toFileOrNull(path.name) }
        } else {
            emptyList()
        }
    }

    override suspend fun readOrNull(file: NoteDrawingFile): String? = onDisk {
        // Why: an id that can't name a file has no drawing here, and must not end the flow of the other notes.
        val path = if (noteIdRegex.matches(file.noteId)) toPath(file) else null
        if (path != null && SystemFileSystem.exists(path)) {
            SystemFileSystem.source(path).buffered().use { it.readString() }
        } else {
            null
        }
    }

    // Why: written beside its place and moved there whole, so an app killed halfway never leaves half a drawing.
    override suspend fun write(
        file: NoteDrawingFile,
        text: String,
    ) {
        onDisk {
            val path = toPath(file)
            val partialPath = Path("$path$PARTIAL_EXTENSION")
            SystemFileSystem.createDirectories(directory.path)
            SystemFileSystem.sink(partialPath).buffered().use { sink -> sink.writeString(text) }
            SystemFileSystem.atomicMove(
                source = partialPath,
                destination = path,
            )
        }
        revision.update(Int::inc)
    }

    override suspend fun delete(file: NoteDrawingFile) {
        onDisk { deletePath(toPath(file)) }
        revision.update(Int::inc)
    }

    override suspend fun deleteAll() {
        onDisk {
            if (SystemFileSystem.exists(directory.path)) {
                SystemFileSystem.list(directory.path).forEach(::deletePath)
            }
        }
        revision.update(Int::inc)
    }

    private suspend fun <T> onDisk(block: () -> T): T = withContext(dispatcher) { mutex.withLock { block() } }

    private fun deletePath(path: Path) {
        SystemFileSystem.delete(
            path = path,
            mustExist = false,
        )
    }

    // Why: a note's id may come from the server, and one that isn't a plain name must never leave the folder.
    private fun toPath(file: NoteDrawingFile): Path {
        require(noteIdRegex.matches(file.noteId)) { "The note id ${file.noteId} can't name a file" }
        return Path(
            directory.path,
            listOf(file.noteId, file.updatedAtEpochMillis, file.status.key, EXTENSION).joinToString(SEPARATOR),
        )
    }

    private fun toFileOrNull(name: String): NoteDrawingFile? {
        val parts = name.split(SEPARATOR)
        if (parts.size != NAME_PARTS) return null
        val (noteId, updatedAt, statusKey) = parts
        return NoteDrawingFile(
            noteId = noteId,
            updatedAtEpochMillis = updatedAt.toLongOrNull() ?: return null,
            status = NoteDrawingFileStatus.entries.find { it.key == statusKey } ?: return null,
        )
    }

    private companion object {
        const val SEPARATOR = "."
        const val EXTENSION = "json"
        const val NAME_PARTS = 4
        const val PARTIAL_EXTENSION = ".part"
    }
}
