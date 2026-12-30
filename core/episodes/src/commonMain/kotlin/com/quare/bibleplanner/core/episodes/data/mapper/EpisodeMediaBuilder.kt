package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.TimelineDto
import com.quare.bibleplanner.core.episodes.data.model.EpisodeFileUrlsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel

// Why: a streamed and a downloaded episode resolve their files the same way, only from another folder.
internal class EpisodeMediaBuilder(
    private val urlBuilder: EpisodeUrlBuilder,
    private val timelineMapper: TimelineMapper,
) {
    fun buildFileUrls(
        dto: TimelineDto,
        languageDirectory: String,
    ): EpisodeFileUrlsModel {
        val media = dto.media
        val imagesDirectory = buildImagesDirectory(
            dto = dto,
            languageDirectory = languageDirectory,
        )
        return EpisodeFileUrlsModel(
            audio = buildAudioUrl(
                dto = dto,
                languageDirectory = languageDirectory,
            ),
            thumbnail = media?.thumbnail?.let { thumbnail ->
                urlBuilder.resolve(
                    directory = languageDirectory,
                    relativePath = thumbnail,
                )
            },
            others = listOfNotNull(media?.subtitles).map { subtitles ->
                urlBuilder.resolve(
                    directory = languageDirectory,
                    relativePath = subtitles,
                )
            } + dto.scenes
                .map { scene ->
                    buildImageUrl(
                        dto = dto,
                        imagesDirectory = imagesDirectory,
                        image = scene.image,
                    )
                }.distinct(),
        )
    }

    fun build(
        dto: TimelineDto,
        languageDirectory: String,
        expiresAtEpochMillis: Long,
        audioFilePath: String?,
        signUrl: (String) -> String,
    ): EpisodeMediaModel {
        val media = dto.media
        val imagesDirectory = buildImagesDirectory(
            dto = dto,
            languageDirectory = languageDirectory,
        )
        return EpisodeMediaModel(
            timeline = timelineMapper.toModel(
                dto = dto,
                imageUrl = { image ->
                    signUrl(
                        buildImageUrl(
                            dto = dto,
                            imagesDirectory = imagesDirectory,
                            image = image,
                        ),
                    )
                },
            ),
            audioUrl = signUrl(
                buildAudioUrl(
                    dto = dto,
                    languageDirectory = languageDirectory,
                ),
            ),
            audioFilePath = audioFilePath,
            subtitlesUrl = media?.subtitles?.let { subtitles ->
                signUrl(
                    urlBuilder.resolve(
                        directory = languageDirectory,
                        relativePath = subtitles,
                    ),
                )
            },
            thumbnail = media?.thumbnail?.let { thumbnail ->
                val url = signUrl(
                    urlBuilder.resolve(
                        directory = languageDirectory,
                        relativePath = thumbnail,
                    ),
                )
                EpisodeImageModel(
                    url = url,
                    cacheKey = url.toEpisodeFileCacheKey(),
                )
            },
            expiresAtEpochMillis = expiresAtEpochMillis,
        )
    }

    private fun buildAudioUrl(
        dto: TimelineDto,
        languageDirectory: String,
    ): String = urlBuilder.resolve(
        directory = languageDirectory,
        relativePath = dto.media?.audio ?: DEFAULT_AUDIO_FILE,
    )

    private fun buildImagesDirectory(
        dto: TimelineDto,
        languageDirectory: String,
    ): String = urlBuilder.resolve(
        directory = languageDirectory,
        relativePath = dto.media?.images ?: DEFAULT_IMAGES_DIRECTORY,
    )

    private fun buildImageUrl(
        dto: TimelineDto,
        imagesDirectory: String,
        image: String,
    ): String = urlBuilder.resolve(
        directory = imagesDirectory,
        relativePath = "${urlBuilder.encodeFileName(image)}.${dto.media?.imageFormat ?: DEFAULT_IMAGE_FORMAT}",
    )

    private companion object {
        const val DEFAULT_AUDIO_FILE = "audio.m4a"
        const val DEFAULT_IMAGES_DIRECTORY = "../images/"
        const val DEFAULT_IMAGE_FORMAT = "webp"
    }
}
