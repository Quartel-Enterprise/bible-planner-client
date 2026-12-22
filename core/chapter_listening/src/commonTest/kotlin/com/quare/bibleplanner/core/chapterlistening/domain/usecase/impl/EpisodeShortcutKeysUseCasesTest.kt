package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeShortcutKeysUseCasesTest {
    private lateinit var repository: FakeSettingsRepository
    private lateinit var observeEpisodeShortcutKeys: ObserveEpisodeShortcutKeysUseCase
    private lateinit var setEpisodeShortcutKeys: SetEpisodeShortcutKeysUseCase

    @BeforeTest
    fun setUp() {
        repository = FakeSettingsRepository(
            ChapterListeningSettingsModel(
                speed = 1f,
                isAutoNextEnabled = true,
                isWordHighlightEnabled = true,
            ),
        )
        observeEpisodeShortcutKeys = ObserveEpisodeShortcutKeysUseCase(repository)
        setEpisodeShortcutKeys = SetEpisodeShortcutKeysUseCase(repository)
    }

    @Test
    fun `GIVEN nothing changed WHEN observing the episode shortcut keys THEN reads none`() = runTest {
        // When
        val keys = observeEpisodeShortcutKeys().first()

        // Then
        assertEquals(emptyMap(), keys)
    }

    @Test
    fun `GIVEN changed keys WHEN saving them THEN the observed value has them`() = runTest {
        // Given
        val keys = mapOf(
            "play_pause" to listOf("space", "p"),
            "mute" to emptyList(),
        )

        // When
        setEpisodeShortcutKeys(keys)

        // Then
        assertEquals(keys, observeEpisodeShortcutKeys().first())
        assertEquals(keys, repository.episodeShortcutKeys.value)
    }
}
