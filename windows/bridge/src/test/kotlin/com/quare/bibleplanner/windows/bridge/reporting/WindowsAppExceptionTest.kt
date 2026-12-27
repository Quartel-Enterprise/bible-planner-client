package com.quare.bibleplanner.windows.bridge.reporting

import com.quare.bibleplanner.windows.bridge.protocol.AppFailureFrame
import com.quare.bibleplanner.windows.bridge.protocol.BridgeRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class WindowsAppExceptionTest {
    private val startFrame = AppFailureFrame(
        type = "BiblePlanner.App.MainWindow",
        method = "StartAsync",
        line = 12,
    )
    private val launchFrame = AppFailureFrame(
        type = "BiblePlanner.App.App",
        method = "OnLaunched",
        line = null,
    )

    @Test
    fun `GIVEN a failure of the app WHEN making its exception THEN the message has its name and message`() {
        // Given
        val failure = createFailure(startFrame)

        // When
        val exception = WindowsAppException(failure)

        // Then
        assertEquals("System.InvalidOperationException: boom", exception.message)
    }

    @Test
    fun `GIVEN frames of the app WHEN making its exception THEN its stack is only those frames in order`() {
        // Given
        val failure = createFailure(startFrame, launchFrame)

        // When
        val exception = WindowsAppException(failure)

        // Then
        assertEquals(
            listOf(
                "BiblePlanner.App.MainWindow" to "StartAsync",
                "BiblePlanner.App.App" to "OnLaunched",
            ),
            exception.stackTrace.map { frame -> frame.className to frame.methodName },
        )
    }

    @Test
    fun `GIVEN a frame with a line and one without WHEN making its exception THEN only the first has a line`() {
        // Given
        val failure = createFailure(startFrame, launchFrame)

        // When
        val exception = WindowsAppException(failure)

        // Then
        val (knownLine, unknownLine) = exception.stackTrace.map(StackTraceElement::getLineNumber)
        assertEquals(12, knownLine)
        assertTrue(unknownLine < 0, "The line is $unknownLine")
    }

    @Test
    fun `GIVEN a failure without frames WHEN making its exception THEN it has no frame of the bridge`() {
        // Given
        val failure = createFailure()

        // When
        val exception = WindowsAppException(failure)

        // Then
        assertEquals(emptyList(), exception.stackTrace.toList())
    }

    private fun createFailure(vararg frames: AppFailureFrame): BridgeRequest.AppFailure = BridgeRequest.AppFailure(
        name = "System.InvalidOperationException",
        message = "boom",
        frames = frames.toList(),
    )
}
