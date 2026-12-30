package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.PromptedVersionModel
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.fake.FakePromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.fake.FakeUpdatePromptPreferences
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.platform.Platform
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ShowUpdatePromptUseCaseTest {
    private val navigator = Navigator()
    private val commands = mutableListOf<NavigationCommand>()
    private val preferences = FakeUpdatePromptPreferences(lastPromptedAt = null)
    private val promptedVersionPreferences = FakePromptedVersionPreferences(promptedVersion = null)
    private var didStartUpdate = false
    private var didInstallDownloadedUpdate = false
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private lateinit var useCase: ShowUpdatePromptUseCase

    @Test
    fun `GIVEN android WHEN showing the prompt THEN starts the native update flow without navigating`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        useCase(
            availability = UpdateAvailability.Available(
                versionId = VERSION_CODE,
                versionName = null,
            ),
            source = UpdatePromptSource.STARTUP,
        )

        // Then
        assertTrue(didStartUpdate)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN android WHEN showing the prompt THEN tracks the prompt shown event with its source`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        useCase(
            availability = UpdateAvailability.Available(
                versionId = VERSION_CODE,
                versionName = null,
            ),
            source = UpdatePromptSource.MANUAL,
        )

        // Then
        assertEquals(
            listOf(
                AnalyticsEventNames.UPDATE_PROMPT_SHOWN to
                    mapOf<String, Any>(AnalyticsParams.SOURCE to UpdatePromptSource.MANUAL),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN ios WHEN showing the prompt THEN navigates to the update dialog without starting the update`() =
        runTest {
            // Given
            prepareScenario(platform = Platform.Ios)

            // When
            useCase(
                availability = UpdateAvailability.Available(versionName = "2.0.0"),
                source = UpdatePromptSource.STARTUP,
            )

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        InAppUpdateNavRoute(
                            versionName = "2.0.0",
                            source = UpdatePromptSource.STARTUP,
                        ),
                    ),
                ),
                commands,
            )
            assertFalse(didStartUpdate)
        }

    @Test
    fun `GIVEN a downloaded update WHEN showing the prompt THEN installs it without asking`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        useCase(
            availability = UpdateAvailability.Downloaded,
            source = UpdatePromptSource.MANUAL,
        )

        // Then
        assertTrue(didInstallDownloadedUpdate)
        assertTrue(commands.isEmpty())
        assertFalse(didStartUpdate)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a downloaded update WHEN showing the prompt THEN records it so the cooldown also covers it`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        useCase(
            availability = UpdateAvailability.Downloaded,
            source = UpdatePromptSource.MANUAL,
        )

        // Then
        assertEquals(NOW, preferences.getLastPromptedAt())
    }

    @Test
    fun `GIVEN a manual check WHEN showing the prompt THEN records it so the cooldown also covers it`() = runTest {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        useCase(
            availability = UpdateAvailability.Available(versionName = "2.0.0"),
            source = UpdatePromptSource.MANUAL,
        )

        // Then
        assertEquals(NOW, preferences.getLastPromptedAt())
    }

    @Test
    fun `GIVEN an automatic prompt WHEN showing it THEN records the last prompt time`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        useCase(
            availability = androidUpdate(VERSION_CODE),
            source = UpdatePromptSource.STARTUP,
        )

        // Then
        assertEquals(NOW, preferences.getLastPromptedAt())
    }

    @Test
    fun `GIVEN android and no prompted version WHEN showing the prompt THEN records its code as prompted once`() =
        runTest {
            // Given
            prepareScenario(platform = Platform.Android)

            // When
            useCase(
                availability = androidUpdate(VERSION_CODE),
                source = UpdatePromptSource.STARTUP,
            )

            // Then
            assertPromptedVersion(
                versionId = VERSION_CODE,
                promptCount = 1,
            )
        }

    @Test
    fun `GIVEN ios and no prompted version WHEN showing the prompt THEN records its name as prompted once`() = runTest {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        useCase(
            availability = UpdateAvailability.Available(versionName = "2.17.0"),
            source = UpdatePromptSource.STARTUP,
        )

        // Then
        assertPromptedVersion(
            versionId = "2.17.0",
            promptCount = 1,
        )
    }

    @Test
    fun `GIVEN a version already prompted WHEN a manual check prompts it again THEN its count goes up`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)
        setPromptedVersion(
            versionId = VERSION_CODE,
            promptCount = 1,
        )

        // When
        useCase(
            availability = androidUpdate(VERSION_CODE),
            source = UpdatePromptSource.MANUAL,
        )

        // Then
        assertPromptedVersion(
            versionId = VERSION_CODE,
            promptCount = 2,
        )
    }

    @Test
    fun `GIVEN an older version prompted many times WHEN showing a newer one THEN its count starts over`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)
        setPromptedVersion(
            versionId = VERSION_CODE,
            promptCount = 5,
        )

        // When
        useCase(
            availability = androidUpdate("67"),
            source = UpdatePromptSource.STARTUP,
        )

        // Then
        assertPromptedVersion(
            versionId = "67",
            promptCount = 1,
        )
    }

    @Test
    fun `GIVEN a downloaded update WHEN showing the prompt THEN does not count as a prompt of the version`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)
        setPromptedVersion(
            versionId = VERSION_CODE,
            promptCount = 1,
        )

        // When
        useCase(
            availability = UpdateAvailability.Downloaded,
            source = UpdatePromptSource.MANUAL,
        )

        // Then
        assertPromptedVersion(
            versionId = VERSION_CODE,
            promptCount = 1,
        )
    }

    private fun androidUpdate(versionCode: String): UpdateAvailability.Available = UpdateAvailability.Available(
        versionId = versionCode,
        versionName = null,
    )

    private suspend fun setPromptedVersion(
        versionId: String,
        promptCount: Int,
    ) {
        promptedVersionPreferences.setPromptedVersion(
            PromptedVersionModel(
                versionId = versionId,
                promptCount = promptCount,
            ),
        )
    }

    private suspend fun assertPromptedVersion(
        versionId: String,
        promptCount: Int,
    ) {
        assertEquals(
            PromptedVersionModel(
                versionId = versionId,
                promptCount = promptCount,
            ),
            promptedVersionPreferences.getPromptedVersion(),
        )
    }

    private fun TestScope.prepareScenario(platform: Platform) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            navigator.commands.collect { commands += it }
        }
        useCase = ShowUpdatePromptUseCase(
            platform = platform,
            startUpdate = { didStartUpdate = true },
            installDownloadedUpdate = { didInstallDownloadedUpdate = true },
            navigator = navigator,
            updatePromptPreferences = preferences,
            promptedVersionPreferences = promptedVersionPreferences,
            currentTimestampProvider = { NOW },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val NOW = 1_700_000_000_000L
        const val VERSION_CODE = "66"
    }
}
