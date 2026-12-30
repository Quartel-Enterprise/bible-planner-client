package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.TimelineDto
import com.quare.bibleplanner.core.episodes.data.model.EpisodeFileUrlsModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeMediaBuilderTest {
    private val json = createEpisodesJson(Json { ignoreUnknownKeys = true })
    private val builder = EpisodeMediaBuilder(
        urlBuilder = EpisodeUrlBuilder(),
        timelineMapper = TimelineMapper(json),
    )

    @Test
    fun `GIVEN a timeline without a media block WHEN building its file URLs THEN uses the default audio and images`() {
        // Given
        val dto = timeline(
            media = null,
            images = listOf("lamp"),
        )

        // When
        val urls = builder.buildFileUrls(
            dto = dto,
            languageDirectory = LANGUAGE_DIRECTORY,
        )

        // Then
        assertEquals(
            EpisodeFileUrlsModel(
                audio = "$BASE_URL/en/audio.m4a",
                thumbnail = null,
                others = listOf("$BASE_URL/images/lamp.webp"),
            ),
            urls,
        )
    }

    @Test
    fun `GIVEN a media block WHEN building the file URLs THEN lists its files with the thumbnail apart`() {
        // Given
        val dto = timeline(
            media = """{"audio": "episode.mp3", "subtitles": "captions.vtt", "thumbnail": "thumb.jpg", """ +
                """"images": "../pictures/", "imageFormat": "jpg"}""",
            images = listOf("lamp"),
        )

        // When
        val urls = builder.buildFileUrls(
            dto = dto,
            languageDirectory = LANGUAGE_DIRECTORY,
        )

        // Then
        assertEquals(
            EpisodeFileUrlsModel(
                audio = "$BASE_URL/en/episode.mp3",
                thumbnail = "$BASE_URL/en/thumb.jpg",
                others = listOf(
                    "$BASE_URL/en/captions.vtt",
                    "$BASE_URL/pictures/lamp.jpg",
                ),
            ),
            urls,
        )
    }

    @Test
    fun `GIVEN scenes repeating a picture WHEN building the file URLs THEN lists each picture once`() {
        // Given
        val dto = timeline(
            media = null,
            images = listOf(
                "lamp",
                "tents",
                "lamp",
            ),
        )

        // When
        val urls = builder.buildFileUrls(
            dto = dto,
            languageDirectory = LANGUAGE_DIRECTORY,
        )

        // Then
        assertEquals(
            listOf(
                "$BASE_URL/images/lamp.webp",
                "$BASE_URL/images/tents.webp",
            ),
            urls.others,
        )
    }

    @Test
    fun `GIVEN a picture name with a space WHEN building the file URLs THEN encodes it`() {
        // Given
        val dto = timeline(
            media = null,
            images = listOf("burning bush"),
        )

        // When
        val urls = builder.buildFileUrls(
            dto = dto,
            languageDirectory = LANGUAGE_DIRECTORY,
        )

        // Then
        assertEquals(listOf("$BASE_URL/images/burning%20bush.webp"), urls.others)
    }

    @Test
    fun `GIVEN a media block WHEN building the media THEN signs every URL and keeps the expiry`() {
        // Given
        val dto = timeline(
            media = """{"subtitles": "captions.vtt", "thumbnail": "thumb.jpg"}""",
            images = listOf("lamp"),
        )

        // When
        val media = builder.build(
            dto = dto,
            languageDirectory = LANGUAGE_DIRECTORY,
            expiresAtEpochMillis = 42L,
            audioFilePath = null,
            signUrl = { url -> "$url?grant=tok" },
        )

        // Then
        assertEquals("$BASE_URL/en/audio.m4a?grant=tok", media.audioUrl)
        assertEquals("$BASE_URL/en/captions.vtt?grant=tok", media.subtitlesUrl)
        assertEquals("$BASE_URL/en/thumb.jpg?grant=tok", media.thumbnail?.url)
        assertEquals("$BASE_URL/en/thumb.jpg", media.thumbnail?.cacheKey)
        assertEquals(
            listOf("$BASE_URL/images/lamp.webp?grant=tok"),
            media.timeline.scenes.map(TimelineSceneModel::imageUrl),
        )
        assertEquals(42L, media.expiresAtEpochMillis)
    }

    @Test
    fun `GIVEN a timeline without subtitles or thumbnail WHEN building the media THEN leaves them out`() {
        // Given
        val dto = timeline(
            media = null,
            images = listOf("lamp"),
        )

        // When
        val media = builder.build(
            dto = dto,
            languageDirectory = LANGUAGE_DIRECTORY,
            expiresAtEpochMillis = 42L,
            audioFilePath = null,
            signUrl = { url -> url },
        )

        // Then
        assertNull(media.subtitlesUrl)
        assertNull(media.thumbnail)
    }

    private fun timeline(
        media: String?,
        images: List<String>,
    ): TimelineDto {
        val scenes = images.joinToString(separator = ",") { image ->
            """{"image": "$image", "motion": "in", "from": {"line": 1, "at": 0}, "to": {"line": 2, "at": 0}}"""
        }
        val mediaField = media?.let { block -> """"media": $block,""" }.orEmpty()
        return json.decodeFromString(
            TimelineDto.serializer(),
            """
            {
              $mediaField
              "episode": {"title": "Before we begin"},
              "speakers": {"guide": "Diego"},
              "lines": [
                {"n": 1, "speaker": "guide", "start": 0.0, "end": 4.0, "text": "Hello"},
                {"n": 2, "speaker": "guide", "start": 4.0, "end": 8.0, "text": "Again"}
              ],
              "cues": [],
              "scenes": [$scenes],
              "elements": []
            }
            """.trimIndent(),
        )
    }

    private companion object {
        const val BASE_URL = "https://media.test/podcasts/genesis/01/v1"
        const val LANGUAGE_DIRECTORY = "$BASE_URL/en/"
    }
}
