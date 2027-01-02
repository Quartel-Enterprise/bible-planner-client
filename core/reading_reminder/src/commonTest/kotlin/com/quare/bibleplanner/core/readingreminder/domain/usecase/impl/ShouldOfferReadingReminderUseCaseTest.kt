package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderOfferRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ShouldOfferReadingReminderUseCaseTest {
    private val reminderTime = LocalTime(
        hour = 7,
        minute = 0,
    )
    private lateinit var shouldOffer: ShouldOfferReadingReminderUseCase

    @Test
    fun `GIVEN an Android phone with the reminder off WHEN a day is finished THEN offers the reminder`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val isOffered = shouldOffer()

        // Then
        assertTrue(isOffered)
    }

    @Test
    fun `GIVEN an iPhone with the reminder off WHEN a day is finished THEN offers the reminder`() = runTest {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        val isOffered = shouldOffer()

        // Then
        assertTrue(isOffered)
    }

    @Test
    fun `GIVEN the web WHEN a day is finished THEN does not offer the reminder`() = runTest {
        // Given
        prepareScenario(platform = Platform.Web)

        // When
        val isOffered = shouldOffer()

        // Then
        assertFalse(isOffered)
    }

    @Test
    fun `GIVEN a Mac WHEN a day is finished THEN does not offer the reminder`() = runTest {
        // Given
        prepareScenario(platform = Platform.Desktop.MacOs)

        // When
        val isOffered = shouldOffer()

        // Then
        assertFalse(isOffered)
    }

    @Test
    fun `GIVEN a Windows computer WHEN a day is finished THEN does not offer the reminder`() = runTest {
        // Given
        prepareScenario(platform = Platform.Desktop.Windows)

        // When
        val isOffered = shouldOffer()

        // Then
        assertFalse(isOffered)
    }

    @Test
    fun `GIVEN a Linux computer WHEN a day is finished THEN does not offer the reminder`() = runTest {
        // Given
        prepareScenario(platform = Platform.Desktop.Linux)

        // When
        val isOffered = shouldOffer()

        // Then
        assertFalse(isOffered)
    }

    @Test
    fun `GIVEN the reminder off and a permission still to ask for WHEN a day is finished THEN offers the reminder`() =
        runTest {
            // Given
            prepareScenario(permissionStatus = NotificationPermissionStatus.CAN_ASK)

            // When
            val isOffered = shouldOffer()

            // Then
            assertTrue(isOffered)
        }

    @Test
    fun `GIVEN the reminder already reminding WHEN a day is finished THEN does not offer it`() = runTest {
        // Given
        prepareScenario(isEnabled = true)

        // When
        val isOffered = shouldOffer()

        // Then
        assertFalse(isOffered)
    }

    @Test
    fun `GIVEN a reminder stored as on without permission WHEN a day is finished THEN offers the reminder`() = runTest {
        // Given
        prepareScenario(
            isEnabled = true,
            permissionStatus = NotificationPermissionStatus.CAN_ASK,
        )

        // When
        val isOffered = shouldOffer()

        // Then
        assertTrue(isOffered)
    }

    @Test
    fun `GIVEN the reminder off and notifications blocked WHEN a day is finished THEN does not offer the reminder`() =
        runTest {
            // Given
            prepareScenario(permissionStatus = NotificationPermissionStatus.BLOCKED)

            // When
            val isOffered = shouldOffer()

            // Then
            assertFalse(isOffered)
        }

    @Test
    fun `GIVEN a reminder on and notifications blocked WHEN a day is finished THEN does not offer the reminder`() =
        runTest {
            // Given
            prepareScenario(
                isEnabled = true,
                permissionStatus = NotificationPermissionStatus.BLOCKED,
            )

            // When
            val isOffered = shouldOffer()

            // Then
            assertFalse(isOffered)
        }

    @Test
    fun `GIVEN an offer already answered and the reminder off WHEN a day is finished THEN does not offer it again`() =
        runTest {
            // Given
            prepareScenario(isAnswered = true)

            // When
            val isOffered = shouldOffer()

            // Then
            assertFalse(isOffered)
        }

    @Test
    fun `GIVEN an answered offer and no permission yet WHEN a day is finished THEN does not offer it again`() =
        runTest {
            // Given
            prepareScenario(
                isAnswered = true,
                isEnabled = true,
                permissionStatus = NotificationPermissionStatus.CAN_ASK,
            )

            // When
            val isOffered = shouldOffer()

            // Then
            assertFalse(isOffered)
        }

    private fun prepareScenario(
        platform: Platform = Platform.Android,
        isEnabled: Boolean = false,
        permissionStatus: NotificationPermissionStatus = NotificationPermissionStatus.GRANTED,
        isAnswered: Boolean = false,
    ) {
        val settings = ReadingReminderSettingsModel(
            isEnabled = isEnabled,
            time = reminderTime,
        )
        shouldOffer = ShouldOfferReadingReminderUseCase(
            platform = platform,
            repository = FakeReadingReminderOfferRepository(isAnswered),
            observeReadingReminderSettings = { MutableStateFlow(settings) },
            getNotificationPermissionStatus = { permissionStatus },
        )
    }
}

private class FakeReadingReminderOfferRepository(
    private val isAnswered: Boolean,
) : ReadingReminderOfferRepository {
    override suspend fun isAnswered(): Boolean = isAnswered

    override suspend fun setAnswered() {
        error("unused")
    }
}
