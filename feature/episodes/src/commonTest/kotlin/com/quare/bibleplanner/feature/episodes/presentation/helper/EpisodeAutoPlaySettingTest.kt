package com.quare.bibleplanner.feature.episodes.presentation.helper

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeAutoPlaySettingTest {
    private lateinit var saved: MutableSharedFlow<Boolean>
    private lateinit var savedWrites: MutableList<Boolean>
    private lateinit var setting: EpisodeAutoPlaySetting

    @Test
    fun `GIVEN nothing read yet WHEN observing THEN emits nothing until the saved value arrives`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()
            val values = mutableListOf<Boolean>()
            backgroundScope.launch { setting.observe().collect { value -> values += value } }

            // When
            val beforeRead = values.toList()
            saved.emit(false)

            // Then
            assertEquals(emptyList(), beforeRead)
            assertEquals(listOf(false), values)
        }

    @Test
    fun `GIVEN a flip still saving WHEN an older saved value arrives THEN keeps showing the flip`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario(isSaveHanging = true)
            val values = mutableListOf<Boolean>()
            backgroundScope.launch { setting.observe().collect { value -> values += value } }
            saved.emit(true)
            backgroundScope.launch { setting.set(false) }

            // When
            saved.emit(true)

            // Then
            assertEquals(listOf(true, false), values)
        }

    @Test
    fun `GIVEN a flip the save confirmed WHEN another player saves a new value THEN follows it`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()
            val values = mutableListOf<Boolean>()
            backgroundScope.launch { setting.observe().collect { value -> values += value } }
            saved.emit(true)
            setting.set(false)
            saved.emit(false)

            // When
            saved.emit(true)

            // Then
            assertEquals(listOf(true, false, true), values)
            assertEquals(listOf(false), savedWrites)
        }

    private fun prepareScenario(isSaveHanging: Boolean = false) {
        saved = MutableSharedFlow()
        savedWrites = mutableListOf()
        setting = EpisodeAutoPlaySetting(
            observeEpisodeAutoPlayEnabled = { saved },
            setEpisodeAutoPlayEnabled = { isEnabled ->
                if (isSaveHanging) awaitCancellation()
                savedWrites += isEnabled
            },
        )
    }
}
