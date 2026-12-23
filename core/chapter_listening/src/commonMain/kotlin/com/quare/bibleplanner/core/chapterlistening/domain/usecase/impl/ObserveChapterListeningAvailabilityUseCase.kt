package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveChapterListeningAvailability
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveStringRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/*
 * Why: the server refuses versions outside the same Remote Config list, so the entry is hidden for them,
 * and for every version while the list isn't known, rather than following a copy baked into the app.
 */
internal class ObserveChapterListeningAvailabilityUseCase(
    private val audioPlayer: ChapterAudioPlayer,
    private val getSelectedVersionIdFlow: GetSelectedVersionIdFlow,
    private val observeBooleanRemoteConfig: ObserveBooleanRemoteConfig,
    private val observeStringRemoteConfig: ObserveStringRemoteConfig,
) : ObserveChapterListeningAvailability {
    override fun invoke(): Flow<ChapterListeningAvailabilityModel> {
        if (!audioPlayer.isSupported) return flowOf(ChapterListeningAvailabilityModel.SWITCHED_OFF)
        return combine(
            observeBooleanRemoteConfig(
                key = CHAPTER_LISTENING_ENABLED_KEY,
                default = false,
            ),
            observeStringRemoteConfig(
                key = CLOUD_VERSIONS_KEY,
                default = "",
            ),
            getSelectedVersionIdFlow(),
        ) { isEnabled, cloudVersions, versionId ->
            when {
                !isEnabled -> ChapterListeningAvailabilityModel.SWITCHED_OFF
                versionId.uppercase() in toVersionIds(cloudVersions) -> ChapterListeningAvailabilityModel.AVAILABLE
                else -> ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED
            }
        }.distinctUntilChanged()
    }

    private fun toVersionIds(cloudVersions: String): Set<String> = cloudVersions
        .split(VERSION_SEPARATOR)
        .map { versionId -> versionId.trim().uppercase() }
        .filter(String::isNotEmpty)
        .toSet()

    private companion object {
        const val CHAPTER_LISTENING_ENABLED_KEY = "chapter_listening_enabled"
        const val CLOUD_VERSIONS_KEY = "listening_cloud_versions"
        const val VERSION_SEPARATOR = ","
    }
}
