package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.testing.FakeCoverRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class CoversFlagUseCasesTest {
    private val animation = CoverAnimation(
        coloredJson = "colored",
        greyJson = "grey",
    )
    private lateinit var remoteFlags: MutableStateFlow<Map<String, Boolean>>
    private lateinit var repository: FakeCoverRepository
    private lateinit var observeCoversEnabled: ObserveCoversEnabledUseCase
    private lateinit var observeCover: ObserveCoverUseCase
    private lateinit var refreshCovers: RefreshCoversUseCase

    @Test
    fun `GIVEN no remote value WHEN observing the flag THEN the covers are off`() = runTest {
        // Given
        prepareScenario(flags = emptyMap())

        // When
        val isEnabled = observeCoversEnabled().first()

        // Then
        assertFalse(isEnabled)
    }

    @Test
    fun `GIVEN the flag on WHEN observing it THEN the covers are on`() = runTest {
        // Given
        prepareScenario(flags = mapOf(FLAG to true))

        // When
        val isEnabled = observeCoversEnabled().first()

        // Then
        assertTrue(isEnabled)
    }

    @Test
    fun `GIVEN the flag off WHEN observing a cover THEN gives null and asks for nothing`() = runTest {
        // Given
        prepareScenario(flags = mapOf(FLAG to false))
        repository.cover.value = animation

        // When
        val cover = observeCover(
            bookId = BookId.RUT,
            kind = CoverKind.BOOK,
        ).first()

        // Then
        assertEquals(null, cover)
        assertEquals(emptyList(), repository.observedCovers)
    }

    @Test
    fun `GIVEN a cover observed WHEN the flag turns on and off THEN shows it only meanwhile`() = runTest {
        // Given
        prepareScenario(flags = emptyMap())
        repository.cover.value = animation
        val covers = mutableListOf<CoverAnimation?>()
        backgroundScope.launch {
            observeCover(
                bookId = BookId.RUT,
                kind = CoverKind.SERIES,
            ).collect(covers::add)
        }
        runCurrent()

        // When
        remoteFlags.value = mapOf(FLAG to true)
        runCurrent()
        remoteFlags.value = mapOf(FLAG to false)
        runCurrent()

        // Then
        assertEquals(listOf(null, animation, null), covers)
        assertEquals(listOf(BookId.RUT to CoverKind.SERIES), repository.observedCovers)
    }

    @Test
    fun `GIVEN the flag off WHEN refreshing the covers THEN downloads nothing and keeps waiting`() = runTest {
        // Given
        prepareScenario(flags = emptyMap())

        // When
        val refresh = backgroundScope.launch { refreshCovers() }
        runCurrent()

        // Then
        assertEquals(0, repository.refreshCount)
        assertTrue(refresh.isActive)
    }

    @Test
    fun `GIVEN the refresh waiting WHEN the flag turns on THEN downloads and keeps waiting`() = runTest {
        // Given
        prepareScenario(flags = emptyMap())
        val refresh = backgroundScope.launch { refreshCovers() }
        runCurrent()

        // When
        remoteFlags.value = mapOf(FLAG to true)
        runCurrent()

        // Then
        assertEquals(1, repository.refreshCount)
        assertTrue(refresh.isActive)
    }

    private fun prepareScenario(flags: Map<String, Boolean>) {
        remoteFlags = MutableStateFlow(flags)
        repository = FakeCoverRepository()
        observeCoversEnabled = ObserveCoversEnabledUseCase(
            object : ObserveBooleanRemoteConfig {
                override fun invoke(
                    key: String,
                    default: Boolean,
                ): Flow<Boolean> = remoteFlags.map { current -> current[key] ?: default }
            },
        )
        observeCover = ObserveCoverUseCase(
            observeCoversEnabled = observeCoversEnabled,
            repository = repository,
        )
        refreshCovers = RefreshCoversUseCase(
            observeCoversEnabled = observeCoversEnabled,
            repository = repository,
        )
    }

    private companion object {
        const val FLAG = "book_covers_enabled"
    }
}
