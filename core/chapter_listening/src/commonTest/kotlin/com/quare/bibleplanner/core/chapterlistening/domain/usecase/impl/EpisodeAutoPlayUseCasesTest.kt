package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class EpisodeAutoPlayUseCasesTest {
    private lateinit var repository: FakeSettingsRepository
    private lateinit var observeEpisodeAutoPlayEnabled: ObserveEpisodeAutoPlayEnabledUseCase
    private lateinit var setEpisodeAutoPlayEnabled: SetEpisodeAutoPlayEnabledUseCase

    @BeforeTest
    fun setUp() {
        repository = FakeSettingsRepository(
            ChapterListeningSettingsModel(
                speed = 1f,
                isAutoNextEnabled = true,
                isWordHighlightEnabled = true,
            ),
        )
        observeEpisodeAutoPlayEnabled = ObserveEpisodeAutoPlayEnabledUseCase(repository)
        setEpisodeAutoPlayEnabled = SetEpisodeAutoPlayEnabledUseCase(repository)
    }

    @Test
    fun `GIVEN nothing changed WHEN observing the episode autoplay THEN reads the saved value`() = runTest {
        // When
        val isEnabled = observeEpisodeAutoPlayEnabled().first()

        // Then
        assertTrue(isEnabled)
    }

    @Test
    fun `GIVEN autoplay on WHEN turning it off THEN the observed value is off`() = runTest {
        // When
        setEpisodeAutoPlayEnabled(false)

        // Then
        assertFalse(observeEpisodeAutoPlayEnabled().first())
        assertFalse(repository.isEpisodeAutoPlayEnabled.value)
    }
}
