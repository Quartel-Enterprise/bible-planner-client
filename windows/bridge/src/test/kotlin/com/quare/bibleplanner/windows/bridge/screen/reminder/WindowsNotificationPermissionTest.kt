package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class WindowsNotificationPermissionTest {
    private lateinit var permission: WindowsNotificationPermission

    @Test
    fun `GIVEN an app that said nothing yet WHEN getting the status THEN waits for its answer`() = runTest {
        // Given
        prepareScenario(answers = emptyList())
        val status = async { permission() }
        runCurrent()
        val isWaiting = status.isActive

        // When
        permission.setAllowed(false)

        // Then
        assertEquals(true to NotificationPermissionStatus.BLOCKED, isWaiting to status.await())
    }

    @Test
    fun `GIVEN notifications Windows blocks WHEN getting the status THEN it is blocked`() = runTest {
        // Given
        prepareScenario(answers = listOf(false))

        // When
        val status = permission()

        // Then
        assertEquals(NotificationPermissionStatus.BLOCKED, status)
    }

    @Test
    fun `GIVEN blocked notifications that are back WHEN getting the status THEN it is granted again`() = runTest {
        // Given
        prepareScenario(answers = listOf(false, true))

        // When
        val status = permission()

        // Then
        assertEquals(NotificationPermissionStatus.GRANTED, status)
    }

    private fun prepareScenario(answers: List<Boolean>) {
        permission = WindowsNotificationPermission().apply { answers.forEach(::setAllowed) }
    }
}
