package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class EpisodeTheaterModeUseCasesTest {
    private lateinit var repository: FakeSettingsRepository
    private lateinit var observeEpisodeTheaterModeEnabled: ObserveEpisodeTheaterModeEnabledUseCase
    private lateinit var setEpisodeTheaterModeEnabled: SetEpisodeTheaterModeEnabledUseCase

    @BeforeTest
    fun setUp() {
        repository = FakeSettingsRepository(
            ChapterListeningSettingsModel(
                speed = 1f,
                isAutoNextEnabled = true,
                isWordHighlightEnabled = true,
            ),
        )
        observeEpisodeTheaterModeEnabled = ObserveEpisodeTheaterModeEnabledUseCase(repository)
        setEpisodeTheaterModeEnabled = SetEpisodeTheaterModeEnabledUseCase(repository)
    }

    @Test
    fun `GIVEN nothing changed WHEN observing the episode theater mode THEN reads the saved value`() = runTest {
        // When
        val isEnabled = observeEpisodeTheaterModeEnabled().first()

        // Then
        assertFalse(isEnabled)
    }

    @Test
    fun `GIVEN the theater mode off WHEN turning it on THEN the observed value is on`() = runTest {
        // When
        setEpisodeTheaterModeEnabled(true)

        // Then
        assertTrue(observeEpisodeTheaterModeEnabled().first())
        assertTrue(repository.isEpisodeTheaterModeEnabled.value)
    }
}
