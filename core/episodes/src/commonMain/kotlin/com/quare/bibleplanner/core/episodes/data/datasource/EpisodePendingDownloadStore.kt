package com.quare.bibleplanner.core.episodes.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.data.dto.EpisodePendingDownloadDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/*
 * Why: the downloads under way, one small file each beside the bytes they resume from, so wiping the downloads folder
 * (a logout) forgets them too. Not a Room table: when it was written, one more entity pushed the generated schema
 * check past the JVM's method size limit, which the Room module's room.validationSplitSize has lifted since.
 */
internal class EpisodePendingDownloadStore(
    private val fileStore: EpisodeDownloadFileStore,
    private val json: Json,
) {
    private val logger = Logger.withTag(LOG_TAG)

    suspend fun getAll(): List<EpisodePendingDownloadDto> = fileStore
        .fetchChildren(PENDING_FOLDER)
        .filter { fileName -> fileName.endsWith(FILE_EXTENSION) }
        .mapNotNull { fileName -> read("$PENDING_FOLDER/$fileName") }
        .sortedBy(EpisodePendingDownloadDto::startedAtEpochMillis)

    suspend fun find(
        book: String,
        episode: Int,
        language: String,
    ): EpisodePendingDownloadDto? = read(
        buildPath(
            book = book,
            episode = episode,
            language = language,
        ),
    )

    suspend fun upsert(download: EpisodePendingDownloadDto) {
        fileStore.writeText(
            relativePath = buildPath(
                book = download.book,
                episode = download.episode,
                language = download.language,
            ),
            text = json.encodeToString(EpisodePendingDownloadDto.serializer(), download),
        )
    }

    suspend fun delete(
        book: String,
        episode: Int,
        language: String,
    ) {
        fileStore.delete(
            buildPath(
                book = book,
                episode = episode,
                language = language,
            ),
        )
    }

    // Why: a file cut short or from an unknown format can't resume anything, so it goes.
    private suspend fun read(path: String): EpisodePendingDownloadDto? {
        val text = fileStore.readTextOrNull(path) ?: return null
        return try {
            json.decodeFromString(EpisodePendingDownloadDto.serializer(), text)
        } catch (exception: SerializationException) {
            logger.w(exception) { "Unreadable pending download $path" }
            fileStore.delete(path)
            null
        }
    }

    private fun buildPath(
        book: String,
        episode: Int,
        language: String,
    ): String = "$PENDING_FOLDER/${book}_${episode}_$language$FILE_EXTENSION"

    private companion object {
        const val LOG_TAG = "EpisodeDownloads"
        const val PENDING_FOLDER = "pending"
        const val FILE_EXTENSION = ".json"
    }
}
