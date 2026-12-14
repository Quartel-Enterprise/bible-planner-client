package com.quare.bibleplanner.core.episodes.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.repository.EpisodeGrant
import io.ktor.http.decodeURLPart

// Why: the transfer of an episode's files into its version folder, which the download repository keeps track of.
internal class EpisodeFilesDownloader(
    private val fileStore: EpisodeDownloadFileStore,
    private val remoteDataSource: EpisodesRemoteDataSource,
    private val urlBuilder: EpisodeUrlBuilder,
) {
    private val logger = Logger.withTag(LOG_TAG)

    /*
     * Why: the audio is nearly all of an episode's bytes and the only file whose size is worth following, so the
     * pictures fill the first tenth of the progress and the audio the rest.
     */
    suspend fun downloadAll(
        files: List<String>,
        audio: String,
        baseUrl: String,
        basePath: String,
        grant: EpisodeGrant,
        onProgress: (Float) -> Unit,
    ): Long {
        var sizeBytes = 0L
        onProgress(0f)
        files.forEachIndexed { index, url ->
            sizeBytes += downloadFile(
                url = url,
                baseUrl = baseUrl,
                basePath = basePath,
                grant = grant,
            )
            onProgress(SMALL_FILES_SHARE * (index + 1) / files.size)
        }
        sizeBytes += downloadAudio(
            url = audio,
            baseUrl = baseUrl,
            basePath = basePath,
            grant = grant,
            onBytes = { written, expected ->
                if (expected != null && expected > 0) {
                    onProgress(SMALL_FILES_SHARE + (1 - SMALL_FILES_SHARE) * written.toFloat() / expected)
                }
            },
        )
        onProgress(1f)
        return sizeBytes
    }

    // Why: the audio is nearly all of an episode's bytes, so a download stopped in the middle goes on from them.
    private suspend fun downloadAudio(
        url: String,
        baseUrl: String,
        basePath: String,
        grant: EpisodeGrant,
        onBytes: (Long, Long?) -> Unit,
    ): Long {
        // Why: an episode without its audio can't play offline, so it isn't kept as downloaded.
        val relativePath = checkNotNull(
            toRelativePathOrNull(
                url = url,
                baseUrl = baseUrl,
            ),
        ) { "The episode audio $url is outside its folder" }
        val path = "$basePath/$relativePath"
        // Why: the audio is the language's own, so one a stopped download already moved in place still counts.
        if (fileStore.hasFile(path)) return fileStore.sizeOf(path)
        fileStore.writeResumableFile(path) { offset, openSink ->
            remoteDataSource.downloadResumableFile(
                url = sign(
                    url = url,
                    grant = grant,
                ),
                offset = offset,
                openSink = openSink,
                onBytes = onBytes,
            )
        }
        return fileStore.sizeOf(path)
    }

    // Why: a file the timeline places outside the episode's folder isn't covered by its grant.
    private fun toRelativePathOrNull(
        url: String,
        baseUrl: String,
    ): String? = url
        .takeIf { fileUrl -> fileUrl.startsWith(baseUrl) }
        ?.removePrefix(baseUrl)
        ?.decodeURLPart()

    private suspend fun downloadFile(
        url: String,
        baseUrl: String,
        basePath: String,
        grant: EpisodeGrant,
    ): Long {
        val relativePath = toRelativePathOrNull(
            url = url,
            baseUrl = baseUrl,
        ) ?: run {
            logger.w { "Skipping the episode file $url outside its folder" }
            return 0L
        }
        val path = "$basePath/$relativePath"
        /*
         * Why: a versioned file never changes, so one already on disk (a picture another language shares) is kept,
         * and counted only in the size of the download that brought it, so the list's total counts it once.
         */
        if (fileStore.hasFile(path)) return 0L
        fileStore.writeFile(path) { sink ->
            remoteDataSource.downloadFile(
                url = sign(
                    url = url,
                    grant = grant,
                ),
                destination = sink,
                onBytes = { _, _ -> },
            )
        }
        return fileStore.sizeOf(path)
    }

    fun sign(
        url: String,
        grant: EpisodeGrant,
    ): String = urlBuilder.withGrant(
        url = url,
        grant = grant.grant,
    )

    private companion object {
        const val LOG_TAG = "EpisodeDownloads"
        const val SMALL_FILES_SHARE = 0.1f
    }
}
