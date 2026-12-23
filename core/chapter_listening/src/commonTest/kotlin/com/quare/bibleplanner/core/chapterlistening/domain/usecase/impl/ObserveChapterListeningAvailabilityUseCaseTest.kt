package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveStringRemoteConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveChapterListeningAvailabilityUseCaseTest {
    private lateinit var useCase: ObserveChapterListeningAvailabilityUseCase
    private lateinit var remoteBooleans: MutableStateFlow<Map<String, Boolean>>
    private lateinit var remoteStrings: MutableStateFlow<Map<String, String>>
    private lateinit var selectedVersionId: MutableStateFlow<String>

    @Test
    fun `GIVEN the switch on and the version in the list WHEN observing THEN listening is available`() = runTest {
        // Given
        prepareScenario()

        // When
        val availability = useCase().first()

        // Then
        assertEquals(ChapterListeningAvailabilityModel.AVAILABLE, availability)
    }

    @Test
    fun `GIVEN a list with spaces and another case WHEN observing THEN still finds the version in it`() = runTest {
        // Given
        prepareScenario(
            cloudVersions = " a21 , Niv ",
            versionId = "nIV",
        )

        // When
        val availability = useCase().first()

        // Then
        assertEquals(ChapterListeningAvailabilityModel.AVAILABLE, availability)
    }

    @Test
    fun `GIVEN the switch on and a version outside the list WHEN observing THEN the version is not enabled`() =
        runTest {
            // Given
            prepareScenario(versionId = "RVR")

            // When
            val availability = useCase().first()

            // Then
            assertEquals(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED, availability)
        }

    @Test
    fun `GIVEN the switch on and no list in Remote Config WHEN observing THEN the version is not enabled`() = runTest {
        // Given
        prepareScenario(cloudVersions = null)

        // When
        val availability = useCase().first()

        // Then
        assertEquals(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED, availability)
    }

    @Test
    fun `GIVEN the switch off and a version outside the list WHEN observing THEN listening is paused`() = runTest {
        // Given
        prepareScenario(
            isEnabled = false,
            versionId = "RVR",
        )

        // When
        val availability = useCase().first()

        // Then
        assertEquals(ChapterListeningAvailabilityModel.SWITCHED_OFF, availability)
    }

    @Test
    fun `GIVEN no switch in Remote Config WHEN observing THEN listening is paused`() = runTest {
        // Given
        prepareScenario(isEnabled = null)

        // When
        val availability = useCase().first()

        // Then
        assertEquals(ChapterListeningAvailabilityModel.SWITCHED_OFF, availability)
    }

    @Test
    fun `GIVEN a platform without an audio player WHEN observing THEN listening is paused`() = runTest {
        // Given
        prepareScenario(isPlayerSupported = false)

        // When
        val availability = useCase().first()

        // Then
        assertEquals(ChapterListeningAvailabilityModel.SWITCHED_OFF, availability)
    }

    @Test
    fun `GIVEN an observer WHEN the person selects a version outside the list THEN emits that it is not enabled`() =
        runTest {
            // Given
            prepareScenario()
            val availabilities = observeAvailabilities()

            // When
            selectedVersionId.value = "RVR"
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    ChapterListeningAvailabilityModel.AVAILABLE,
                    ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED,
                ),
                availabilities,
            )
        }

    @Test
    fun `GIVEN an observer WHEN the switch goes off THEN emits that listening is paused`() = runTest {
        // Given
        prepareScenario()
        val availabilities = observeAvailabilities()

        // When
        remoteBooleans.value = mapOf(ENABLED_KEY to false)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                ChapterListeningAvailabilityModel.AVAILABLE,
                ChapterListeningAvailabilityModel.SWITCHED_OFF,
            ),
            availabilities,
        )
    }

    @Test
    fun `GIVEN an observer of a version outside the list WHEN the list gains it THEN emits that it is available`() =
        runTest {
            // Given
            prepareScenario(versionId = "RVR")
            val availabilities = observeAvailabilities()

            // When
            remoteStrings.value = mapOf(CLOUD_VERSIONS_KEY to "A21,NIV,RVR")
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED,
                    ChapterListeningAvailabilityModel.AVAILABLE,
                ),
                availabilities,
            )
        }

    @Test
    fun `GIVEN an observer WHEN the person selects another version of the list THEN does not repeat the value`() =
        runTest {
            // Given
            prepareScenario()
            val availabilities = observeAvailabilities()

            // When
            selectedVersionId.value = "NIV"
            runCurrent()

            // Then
            assertEquals(listOf(ChapterListeningAvailabilityModel.AVAILABLE), availabilities)
        }

    private fun TestScope.observeAvailabilities(): List<ChapterListeningAvailabilityModel> {
        val availabilities = mutableListOf<ChapterListeningAvailabilityModel>()
        backgroundScope.launch { useCase().collect(availabilities::add) }
        runCurrent()
        return availabilities
    }

    private fun prepareScenario(
        isPlayerSupported: Boolean = true,
        isEnabled: Boolean? = true,
        cloudVersions: String? = "A21,NIV",
        versionId: String = "A21",
    ) {
        remoteBooleans = MutableStateFlow(isEnabled?.let { mapOf(ENABLED_KEY to it) }.orEmpty())
        remoteStrings = MutableStateFlow(cloudVersions?.let { mapOf(CLOUD_VERSIONS_KEY to it) }.orEmpty())
        selectedVersionId = MutableStateFlow(versionId)
        useCase = ObserveChapterListeningAvailabilityUseCase(
            audioPlayer = FakeChapterAudioPlayer().apply { isSupported = isPlayerSupported },
            getSelectedVersionIdFlow = { selectedVersionId },
            observeBooleanRemoteConfig = RemoteBooleans(remoteBooleans),
            observeStringRemoteConfig = RemoteStrings(remoteStrings),
        )
    }

    private companion object {
        const val ENABLED_KEY = "chapter_listening_enabled"
        const val CLOUD_VERSIONS_KEY = "listening_cloud_versions"
    }
}

private class RemoteBooleans(
    private val values: Flow<Map<String, Boolean>>,
) : ObserveBooleanRemoteConfig {
    override fun invoke(
        key: String,
        default: Boolean,
    ): Flow<Boolean> = values.map { it[key] ?: default }
}

private class RemoteStrings(
    private val values: Flow<Map<String, String>>,
) : ObserveStringRemoteConfig {
    override fun invoke(
        key: String,
        default: String,
    ): Flow<String> = values.map { it[key] ?: default }
}
