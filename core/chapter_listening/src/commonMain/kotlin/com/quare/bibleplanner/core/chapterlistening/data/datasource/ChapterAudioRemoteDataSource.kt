package com.quare.bibleplanner.core.chapterlistening.data.datasource

import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioResponseDto
import kotlinx.io.Sink

internal interface ChapterAudioRemoteDataSource {
    suspend fun fetchChapterAudio(request: ChapterAudioRequestDto): ChapterAudioResponseDto

    suspend fun downloadText(url: String): String

    suspend fun downloadAudio(
        url: String,
        destination: Sink,
    )
}
