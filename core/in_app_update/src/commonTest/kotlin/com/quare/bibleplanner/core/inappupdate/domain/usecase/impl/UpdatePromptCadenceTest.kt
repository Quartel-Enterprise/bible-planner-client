package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.HasCooldownElapsedUseCase
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.fake.FakePromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.fake.FakeUpdatePromptPreferences
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.platform.Platform
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

/**
 * The days a person who opens the app every day is prompted on, with the real use cases working together: the check
 * of whether a prompt is due reads what the previous prompts recorded.
 */
internal class UpdatePromptCadenceTest {
    private val promptedDays = mutableListOf<Int>()
    private var today = 0
    private var versionInStore = OLDER_VERSION
    private lateinit var showUpdatePrompt: ShowUpdatePromptUseCase
    private lateinit var requestUpdatePromptIfNeeded: RequestUpdatePromptIfNeededUseCase

    @BeforeTest
    fun setUp() {
        val updatePromptPreferences = FakeUpdatePromptPreferences(lastPromptedAt = null)
        val promptedVersionPreferences = FakePromptedVersionPreferences(promptedVersion = null)
        val currentTimestampProvider = CurrentTimestampProvider { START + today.days.inWholeMilliseconds }
        showUpdatePrompt = ShowUpdatePromptUseCase(
            platform = Platform.Android,
            startUpdate = { promptedDays += today },
            installDownloadedUpdate = { error("unused") },
            navigator = Navigator(),
            updatePromptPreferences = updatePromptPreferences,
            promptedVersionPreferences = promptedVersionPreferences,
            currentTimestampProvider = currentTimestampProvider,
            trackEvent = { _, _ -> },
        )
        requestUpdatePromptIfNeeded = RequestUpdatePromptIfNeededUseCase(
            checkForUpdate = { availableUpdate() },
            isUpdatePromptDue = IsUpdatePromptDueUseCase(
                updatePromptPreferences = updatePromptPreferences,
                promptedVersionPreferences = promptedVersionPreferences,
                hasCooldownElapsed = HasCooldownElapsedUseCase(currentTimestampProvider),
            ),
            showUpdatePrompt = showUpdatePrompt,
            appForegroundStateHolder = AppForegroundStateHolder().apply(AppForegroundStateHolder::onForegrounded),
            currentTimestampProvider = currentTimestampProvider,
            hasCooldownElapsed = HasCooldownElapsedUseCase(currentTimestampProvider),
        )
    }

    @Test
    fun `GIVEN a pending version WHEN opening the app daily THEN prompts at once then after 3 days then weekly`() =
        runTest {
            // When
            openAppDaily(
                days = 0..24,
                version = OLDER_VERSION,
            )

            // Then
            assertEquals(listOf(0, 3, 10, 17, 24), promptedDays)
        }

    @Test
    fun `GIVEN a version already prompted twice WHEN a newer one comes out THEN the cadence starts over`() = runTest {
        // Given
        openAppDaily(
            days = 0..4,
            version = OLDER_VERSION,
        )

        // When
        openAppDaily(
            days = 5..15,
            version = NEWER_VERSION,
        )

        // Then
        assertEquals(listOf(0, 3, 5, 8, 15), promptedDays)
    }

    @Test
    fun `GIVEN a manual check after the first prompt WHEN opening the app daily THEN waits 7 days from it`() = runTest {
        // Given
        openAppDaily(
            days = 0..0,
            version = OLDER_VERSION,
        )
        checkManually(
            day = 1,
            version = OLDER_VERSION,
        )

        // When
        openAppDaily(
            days = 1..15,
            version = OLDER_VERSION,
        )

        // Then
        assertEquals(listOf(0, 1, 8, 15), promptedDays)
    }

    @Test
    fun `GIVEN a manual check is the first prompt WHEN opening the app daily THEN waits 3 days from it`() = runTest {
        // Given
        checkManually(
            day = 0,
            version = OLDER_VERSION,
        )

        // When
        openAppDaily(
            days = 0..10,
            version = OLDER_VERSION,
        )

        // Then
        assertEquals(listOf(0, 3, 10), promptedDays)
    }

    @Test
    fun `GIVEN a manual check answered with the older version WHEN the newer one is back THEN does not start over`() =
        runTest {
            // Given
            openAppDaily(
                days = 0..0,
                version = NEWER_VERSION,
            )
            checkManually(
                day = 1,
                version = OLDER_VERSION,
            )

            // When
            openAppDaily(
                days = 2..2,
                version = NEWER_VERSION,
            )

            // Then
            assertEquals(listOf(0, 1), promptedDays)
        }

    @Test
    fun `GIVEN weekly prompts WHEN one is answered with the older version THEN the next still waits 7 days`() =
        runTest {
            // Given
            openAppDaily(
                days = 0..9,
                version = NEWER_VERSION,
            )

            // When
            openAppDaily(
                days = 10..17,
                version = OLDER_VERSION,
            )

            // Then
            assertEquals(listOf(0, 3, 10, 17), promptedDays)
        }

    private suspend fun openAppDaily(
        days: IntRange,
        version: String,
    ) {
        versionInStore = version
        days.forEach { day ->
            today = day
            requestUpdatePromptIfNeeded()
        }
    }

    private suspend fun checkManually(
        day: Int,
        version: String,
    ) {
        versionInStore = version
        today = day
        showUpdatePrompt(
            availability = availableUpdate(),
            source = UpdatePromptSource.MANUAL,
        )
    }

    private fun availableUpdate(): UpdateAvailability.Available = UpdateAvailability.Available(
        versionId = versionInStore,
        versionName = null,
    )

    private companion object {
        const val START = 1_700_000_000_000L
        const val OLDER_VERSION = "66"
        const val NEWER_VERSION = "67"
    }
}
