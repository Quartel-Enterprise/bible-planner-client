package com.quare.bibleplanner.core.episodes.data.datasource

import kotlinx.io.Sink

// Why: paths are relative to the downloads folder, so the folder can move between installs without a migration.
internal interface EpisodeDownloadFileStore {
    val isSupported: Boolean

    fun toFileUrl(relativePath: String): String

    fun toFilePath(relativePath: String): String

    fun toRelativePathOrNull(fileUrl: String): String?

    suspend fun hasFile(relativePath: String): Boolean

    suspend fun readTextOrNull(relativePath: String): String?

    suspend fun writeText(
        relativePath: String,
        text: String,
    )

    suspend fun writeFile(
        relativePath: String,
        write: suspend (Sink) -> Unit,
    )

    /*
     * Why: the bytes already written are kept when the download stops (cancelled, the app suspended or closed, the
     * connection lost), so it goes on from them; only a storage failure drops them. write gets how many there are
     * and opens the sink, appending or not.
     */
    suspend fun writeResumableFile(
        relativePath: String,
        write: suspend (Long, (Boolean) -> Sink) -> Unit,
    )

    suspend fun sizeOf(relativePath: String): Long

    // Why: the names of the folder's entries, none when it doesn't exist.
    suspend fun fetchChildren(relativePath: String): List<String>

    // Why: the resumable files under keptFolders belong to downloads that resume, so only they stay.
    suspend fun deletePartialFiles(keptFolders: Set<String>)

    suspend fun delete(relativePath: String)

    suspend fun deleteAll()
}
