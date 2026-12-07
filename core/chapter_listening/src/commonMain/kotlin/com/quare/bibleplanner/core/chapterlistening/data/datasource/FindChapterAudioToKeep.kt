package com.quare.bibleplanner.core.chapterlistening.data.datasource

import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioCacheEntryDto

// Why: an older, smaller chapter that still fits is kept even when a more recent, larger one is dropped.
internal fun findChapterAudioToKeep(
    entries: List<ChapterAudioCacheEntryDto>,
    reservedBytes: Long,
    maxBytes: Long,
): List<ChapterAudioCacheEntryDto> {
    var totalBytes = reservedBytes
    return entries
        .sortedByDescending(ChapterAudioCacheEntryDto::lastUsedAt)
        .filter { entry ->
            val fits = totalBytes + entry.bytes <= maxBytes
            if (fits) totalBytes += entry.bytes
            fits
        }
}
