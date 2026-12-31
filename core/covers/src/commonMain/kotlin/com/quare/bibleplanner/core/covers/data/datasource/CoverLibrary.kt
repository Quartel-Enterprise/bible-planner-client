package com.quare.bibleplanner.core.covers.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.covers.data.dto.BookCoverVersesDto
import com.quare.bibleplanner.core.covers.data.dto.SavedCoversDto
import com.quare.bibleplanner.core.covers.data.mapper.COVERS_INDEX_PATH
import com.quare.bibleplanner.core.covers.data.mapper.decodeCoversIndex
import com.quare.bibleplanner.core.covers.data.mapper.hasGreyCopy
import com.quare.bibleplanner.core.covers.data.mapper.toGreyPath
import com.quare.bibleplanner.core.covers.data.mapper.toPath
import com.quare.bibleplanner.core.covers.data.model.CoverKey
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/*
 * Why: the covers the device has. The saved state says which version is the current one and what of it is there, so a
 * version being downloaded beside it is never read before it is whole.
 */
internal class CoverLibrary(
    private val store: CoverStore,
    private val json: Json,
) {
    private val savedCovers = MutableStateFlow<SavedCoversDto?>(null)
    private val stateMutex = Mutex()
    private var isLoaded = false

    // Why: what was saved in an earlier launch comes first, so a screen never sees an empty state it would draw.
    fun observeSaved(): Flow<SavedCoversDto?> = flow {
        getSaved()
        emitAll(savedCovers)
    }

    suspend fun getSaved(): SavedCoversDto? = stateMutex.withLock {
        if (!isLoaded) {
            savedCovers.value = readSavedOrNull()
            isLoaded = true
        }
        savedCovers.value
    }

    // Why: for a version downloaded whole, which takes the place of whatever was there.
    suspend fun save(saved: SavedCoversDto) {
        stateMutex.withLock { write(saved) }
    }

    /*
     * Why: a file can be found missing, or another tab of the browser can move to a new version, while a download goes
     * on. So a change is made to what is stored at that moment, and to no other version than the one it was meant for.
     */
    suspend fun update(
        version: String,
        change: (SavedCoversDto) -> SavedCoversDto,
    ): SavedCoversDto? = stateMutex.withLock {
        val stored = readSavedOrNull()
        if (stored?.version == version) {
            change(stored).also { write(it) }
        } else {
            savedCovers.value = stored
            null
        }
    }

    private suspend fun write(saved: SavedCoversDto) {
        store.writeText(
            path = STATE_PATH,
            text = json.encodeToString(SavedCoversDto.serializer(), saved),
        )
        savedCovers.value = saved
        isLoaded = true
    }

    suspend fun saveIndex(
        version: String,
        indexJson: String,
    ) {
        store.writeText(
            path = "$version/$COVERS_INDEX_PATH",
            text = indexJson,
        )
    }

    suspend fun saveCover(
        version: String,
        key: CoverKey,
        cover: CoverAnimation,
    ) {
        store.writeText(
            path = "$version/${key.toPath()}",
            text = cover.coloredJson,
        )
        cover.greyJson?.let { greyJson ->
            store.writeText(
                path = "$version/${key.toGreyPath()}",
                text = greyJson,
            )
        }
    }

    suspend fun readCoverOrNull(
        version: String,
        key: CoverKey,
    ): CoverAnimation? {
        val coloredJson = store.readTextOrNull("$version/${key.toPath()}")
        val greyJson = if (key.kind.hasGreyCopy) store.readTextOrNull("$version/${key.toGreyPath()}") else null
        if (coloredJson == null || (greyJson == null && key.kind.hasGreyCopy)) {
            // Why: a book the version was published without never had a file, so nothing is gone.
            if (readIndexOrNull(version)?.contains(key.book) == true) {
                forgetCover(
                    version = version,
                    key = key,
                )
            }
            return null
        }
        return CoverAnimation(
            coloredJson = coloredJson,
            greyJson = greyJson,
        )
    }

    suspend fun readIndexOrNull(version: String): Map<String, BookCoverVersesDto>? {
        val index = suspendRunCatching {
            store.readTextOrNull("$version/$COVERS_INDEX_PATH")?.let { json.decodeCoversIndex(it) }
        }.onFailure { error -> Logger.w(error) { "The covers' index can't be read" } }.getOrNull()
        if (index == null) forgetVersion(version)
        return index
    }

    // Why: what is left of another version only takes space, so failing to delete it is no failure of the download.
    suspend fun deleteVersionsExcept(version: String?) {
        suspendRunCatching { store.deleteFoldersExcept(version) }
            .onFailure { error -> Logger.w(error) { "The other covers couldn't be deleted" } }
    }

    /*
     * Why: the index the state promises can be gone: the storage was cleared, or another tab of the browser moved to a new
     * version. The state is read again, and forgotten when it still promises it, so the covers download again.
     */
    private suspend fun forgetVersion(version: String) {
        stateMutex.withLock {
            if (savedCovers.value?.version == version) {
                val stored = readSavedOrNull()?.takeIf { it.version != version }
                savedCovers.value = stored
                // Why: it runs when the storage may be failing as a whole, and a screen only needs to go back to its icon.
                if (stored == null) {
                    suspendRunCatching { store.delete(STATE_PATH) }
                        .onFailure { error -> Logger.w(error) { "The covers' state couldn't be deleted" } }
                }
            }
        }
    }

    // Why: only what the missing file came with downloads again, not everything the device has.
    private suspend fun forgetCover(
        version: String,
        key: CoverKey,
    ) {
        suspendRunCatching {
            update(version) { saved ->
                when (key.kind) {
                    CoverKind.BOOK -> saved.copy(hasBookCovers = false)
                    CoverKind.BOOK_HEADER -> saved.copy(headerBooks = saved.headerBooks - key.book)
                    CoverKind.SERIES -> saved.copy(hasSeriesCovers = false)
                }
            }
        }.onFailure { error -> Logger.w(error) { "The missing cover couldn't be noted" } }
    }

    private suspend fun readSavedOrNull(): SavedCoversDto? = suspendRunCatching {
        store.readTextOrNull(STATE_PATH)?.let { json.decodeFromString(SavedCoversDto.serializer(), it) }
    }.getOrNull()

    private companion object {
        const val STATE_PATH = "state.json"
    }
}
