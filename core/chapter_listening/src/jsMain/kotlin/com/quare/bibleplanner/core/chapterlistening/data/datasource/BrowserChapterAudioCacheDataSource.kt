package com.quare.bibleplanner.core.chapterlistening.data.datasource

import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioCacheEntryDto
import com.quare.bibleplanner.core.chapterlistening.data.model.CachedChapterAudio
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.Buffer
import kotlinx.io.Sink
import kotlinx.io.readByteArray
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

/*
 * Why: a page has no file system to keep the audio in, so each chapter is a blob held while the page is
 * open, which the audio element plays through its object URL.
 */
internal class BrowserChapterAudioCacheDataSource(
    private val maxBytes: Long,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : ChapterAudioCacheDataSource {
    private val mutex = Mutex()
    private var entries = listOf<ChapterAudioCacheEntryDto>()
    private val audioByFileName = mutableMapOf<String, BrowserChapterAudio>()

    // Why: a replaced revision may still be playing, so its blob stays, and counts, until it is removed.
    private val retiredBytesByUrl = mutableMapOf<String, Long>()

    override suspend fun find(chapterKey: String): CachedChapterAudio? = mutex.withLock {
        val entry = entries.find { it.chapterKey == chapterKey } ?: return@withLock null
        val audio = audioByFileName.getValue(entry.fileName)
        val now = currentTimestampProvider.getCurrentTimestamp()
        entries = entries.map { if (it == entry) it.copy(lastUsedAt = now) else it }
        CachedChapterAudio(
            audioPath = audio.url,
            manifest = audio.manifest,
        )
    }

    override suspend fun findFileName(chapterKey: String): String? = mutex.withLock {
        entries.find { it.chapterKey == chapterKey }?.fileName
    }

    override suspend fun save(
        chapterKey: String,
        fileName: String,
        readManifest: suspend () -> String,
        writeAudio: suspend (Sink) -> Unit,
    ): CachedChapterAudio {
        val buffer = Buffer()
        writeAudio(buffer)
        val manifest = readManifest()
        val bytes = buffer.readByteArray()
        return mutex.withLock {
            val audio = BrowserChapterAudio(
                url = URL.createObjectURL(Blob(arrayOf<dynamic>(bytes), BlobPropertyBag(type = AUDIO_TYPE))),
                manifest = manifest,
            )
            val entry = ChapterAudioCacheEntryDto(
                chapterKey = chapterKey,
                fileName = fileName,
                bytes = bytes.size.toLong() + manifest.encodeToByteArray().size,
                lastUsedAt = currentTimestampProvider.getCurrentTimestamp(),
            )
            val (replaced, others) = entries.partition { it.chapterKey == chapterKey }
            replaced.forEach { retired ->
                audioByFileName.remove(retired.fileName)?.let { retiredAudio ->
                    retiredBytesByUrl[retiredAudio.url] = retired.bytes
                }
            }
            val kept = findChapterAudioToKeep(
                entries = others,
                reservedBytes = entry.bytes + retiredBytesByUrl.values.sum(),
                maxBytes = maxBytes,
            )
            (others - kept.toSet()).forEach { evicted -> release(evicted.fileName) }
            audioByFileName[fileName] = audio
            entries = kept + entry
            CachedChapterAudio(
                audioPath = audio.url,
                manifest = manifest,
            )
        }
    }

    override suspend fun remove(audioPath: String) {
        mutex.withLock {
            val fileName = audioByFileName.entries.find { (_, audio) -> audio.url == audioPath }?.key
            if (fileName == null) {
                if (retiredBytesByUrl.remove(audioPath) != null) URL.revokeObjectURL(audioPath)
                return@withLock
            }
            release(fileName)
            entries = entries.filter { it.fileName != fileName }
        }
    }

    private fun release(fileName: String) {
        audioByFileName.remove(fileName)?.let { audio -> URL.revokeObjectURL(audio.url) }
    }

    private companion object {
        const val AUDIO_TYPE = "audio/mpeg"
    }
}
