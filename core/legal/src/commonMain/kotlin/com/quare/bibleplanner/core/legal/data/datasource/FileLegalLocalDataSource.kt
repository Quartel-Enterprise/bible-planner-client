package com.quare.bibleplanner.core.legal.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.legal.data.dto.SavedLegalTextDto
import com.quare.bibleplanner.core.legal.data.model.LegalTextDirectory
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json

/*
 * Why: one small JSON file per page and language, not a Room table: the texts are a handful of whole documents nothing
 * queries. When it was written the database was also at the size limit of a JVM method, which the Room module's
 * room.validationSplitSize has lifted since.
 */
internal class FileLegalLocalDataSource(
    private val directory: LegalTextDirectory,
    private val dispatcher: CoroutineDispatcher,
) : LegalLocalDataSource {
    // Why: every text read or saved since the launch, so a screen follows the download that replaces its text.
    private val texts = MutableStateFlow<Map<LegalTextKey, SavedLegalTextDto>>(emptyMap())
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override fun observeText(key: LegalTextKey): Flow<SavedLegalTextDto?> = flow {
        getText(key)
        emitAll(texts.map { it[key] }.distinctUntilChanged())
    }

    override suspend fun getText(key: LegalTextKey): SavedLegalTextDto? {
        if (key !in texts.value) {
            readFile(key)?.let { saved ->
                // Why: a download may have saved a newer text while this file was being read.
                texts.update { current -> if (key in current) current else current + (key to saved) }
            }
        }
        return texts.value[key]
    }

    // Why: a full disk still leaves the text readable until the app closes; the next launch downloads it again.
    override suspend fun saveText(
        key: LegalTextKey,
        text: SavedLegalTextDto,
    ) {
        texts.update { current -> current + (key to text) }
        suspendRunCatching {
            writeFile(
                key = key,
                text = text,
            )
        }.onFailure { error -> Logger.w(error) { "The legal text couldn't be saved on the device" } }
    }

    // Why: a file that can't be read counts as none, so the text is downloaded again.
    private suspend fun readFile(key: LegalTextKey): SavedLegalTextDto? = suspendRunCatching {
        withContext(dispatcher) {
            toPath(key)
                ?.takeIf(SystemFileSystem::exists)
                ?.let { path -> SystemFileSystem.source(path).buffered().use { it.readString() } }
                ?.let { content -> json.decodeFromString<SavedLegalTextDto>(content) }
        }
    }.getOrNull()

    // Why: written beside its place and moved there whole, so a write cut short never replaces a good text.
    private suspend fun writeFile(
        key: LegalTextKey,
        text: SavedLegalTextDto,
    ) {
        withContext(dispatcher) {
            val path = toPath(key) ?: return@withContext
            val partialPath = Path("$path$PARTIAL_EXTENSION")
            path.parent?.let(SystemFileSystem::createDirectories)
            SystemFileSystem.sink(partialPath).buffered().use { sink ->
                sink.writeString(json.encodeToString(text))
            }
            SystemFileSystem.atomicMove(
                source = partialPath,
                destination = path,
            )
        }
    }

    private fun toPath(key: LegalTextKey): Path? = directory.path?.let { root ->
        Path(root, "${key.page.slug}.${key.languageCode}.json")
    }

    private companion object {
        const val PARTIAL_EXTENSION = ".part"
    }
}
