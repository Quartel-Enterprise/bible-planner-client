package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.date.HasCooldownElapsedUseCase
import com.quare.bibleplanner.core.inappupdate.domain.model.PromptedVersionModel
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.fake.FakePromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.fake.FakeUpdatePromptPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

internal class IsUpdatePromptDueUseCaseTest {
    private val oneMillisecond = 1.milliseconds
    private lateinit var useCase: IsUpdatePromptDueUseCase

    @Test
    fun `GIVEN no version was ever prompted WHEN an update is available THEN the prompt is due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = null,
            timeSinceLastPrompt = null,
        )

        // When
        val isDue = useCase(androidUpdate("66"))

        // Then
        assertTrue(isDue)
    }

    @Test
    fun `GIVEN only a recent prompt time from the previous app version WHEN checking THEN the prompt is due`() =
        runTest {
            // Given
            prepareScenario(
                promptedVersion = null,
                timeSinceLastPrompt = 1.minutes,
            )

            // When
            val isDue = useCase(androidUpdate("66"))

            // Then
            assertTrue(isDue)
        }

    @Test
    fun `GIVEN a version prompted once WHEN almost 3 days passed THEN the prompt is not due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "66",
                promptCount = 1,
            ),
            timeSinceLastPrompt = 3.days - oneMillisecond,
        )

        // When
        val isDue = useCase(androidUpdate("66"))

        // Then
        assertFalse(isDue)
    }

    @Test
    fun `GIVEN a version prompted once WHEN 3 days passed THEN the prompt is due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "66",
                promptCount = 1,
            ),
            timeSinceLastPrompt = 3.days,
        )

        // When
        val isDue = useCase(androidUpdate("66"))

        // Then
        assertTrue(isDue)
    }

    @Test
    fun `GIVEN a version prompted twice WHEN almost 7 days passed THEN the prompt is not due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "66",
                promptCount = 2,
            ),
            timeSinceLastPrompt = 7.days - oneMillisecond,
        )

        // When
        val isDue = useCase(androidUpdate("66"))

        // Then
        assertFalse(isDue)
    }

    @Test
    fun `GIVEN a version prompted twice WHEN 7 days passed THEN the prompt is due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "66",
                promptCount = 2,
            ),
            timeSinceLastPrompt = 7.days,
        )

        // When
        val isDue = useCase(androidUpdate("66"))

        // Then
        assertTrue(isDue)
    }

    @Test
    fun `GIVEN a version code prompted a minute ago WHEN the next code is available THEN the prompt is due`() =
        runTest {
            // Given
            prepareScenario(
                promptedVersion = promptedVersion(
                    versionId = "66",
                    promptCount = 2,
                ),
                timeSinceLastPrompt = 1.minutes,
            )

            // When
            val isDue = useCase(androidUpdate("67"))

            // Then
            assertTrue(isDue)
        }

    @Test
    fun `GIVEN version code 99 prompted a minute ago WHEN code 100 is available THEN the prompt is due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "99",
                promptCount = 1,
            ),
            timeSinceLastPrompt = 1.minutes,
        )

        // When
        val isDue = useCase(androidUpdate("100"))

        // Then
        assertTrue(isDue)
    }

    @Test
    fun `GIVEN version name 2-9-0 prompted a minute ago WHEN 2-10-0 is available THEN the prompt is due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "2.9.0",
                promptCount = 1,
            ),
            timeSinceLastPrompt = 1.minutes,
        )

        // When
        val isDue = useCase(UpdateAvailability.Available(versionName = "2.10.0"))

        // Then
        assertTrue(isDue)
    }

    @Test
    fun `GIVEN a version name prompted a minute ago WHEN the same name is available THEN the prompt is not due`() =
        runTest {
            // Given
            prepareScenario(
                promptedVersion = promptedVersion(
                    versionId = "2.17.0",
                    promptCount = 1,
                ),
                timeSinceLastPrompt = 1.minutes,
            )

            // When
            val isDue = useCase(UpdateAvailability.Available(versionName = "2.17.0"))

            // Then
            assertFalse(isDue)
        }

    @Test
    fun `GIVEN version code 100 prompted a minute ago WHEN the store answers 99 THEN the prompt is not due`() =
        runTest {
            // Given
            prepareScenario(
                promptedVersion = promptedVersion(
                    versionId = "100",
                    promptCount = 1,
                ),
                timeSinceLastPrompt = 1.minutes,
            )

            // When
            val isDue = useCase(androidUpdate("99"))

            // Then
            assertFalse(isDue)
        }

    @Test
    fun `GIVEN a version prompted 3 days ago WHEN the store answers an older one THEN the prompt is due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "67",
                promptCount = 1,
            ),
            timeSinceLastPrompt = 3.days,
        )

        // When
        val isDue = useCase(androidUpdate("66"))

        // Then
        assertTrue(isDue)
    }

    @Test
    fun `GIVEN a last prompt in the future WHEN the same version is available THEN the prompt is due`() = runTest {
        // Given
        prepareScenario(
            promptedVersion = promptedVersion(
                versionId = "66",
                promptCount = 2,
            ),
            timeSinceLastPrompt = -(1.days),
        )

        // When
        val isDue = useCase(androidUpdate("66"))

        // Then
        assertTrue(isDue)
    }

    private fun androidUpdate(versionCode: String): UpdateAvailability.Available = UpdateAvailability.Available(
        versionId = versionCode,
        versionName = null,
    )

    private fun promptedVersion(
        versionId: String,
        promptCount: Int,
    ): PromptedVersionModel = PromptedVersionModel(
        versionId = versionId,
        promptCount = promptCount,
    )

    private fun prepareScenario(
        promptedVersion: PromptedVersionModel?,
        timeSinceLastPrompt: Duration?,
    ) {
        useCase = IsUpdatePromptDueUseCase(
            updatePromptPreferences = FakeUpdatePromptPreferences(
                lastPromptedAt = timeSinceLastPrompt?.let { duration -> NOW - duration.inWholeMilliseconds },
            ),
            promptedVersionPreferences = FakePromptedVersionPreferences(promptedVersion),
            hasCooldownElapsed = HasCooldownElapsedUseCase { NOW },
        )
    }

    private companion object {
        const val NOW = 1_700_000_000_000L
    }
}
