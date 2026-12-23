package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneAnswerModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnswerPairedWatchUseCaseTest {
    private lateinit var useCase: AnswerPairedWatchUseCase
    private lateinit var answeredCodes: MutableList<String>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var notifiedWatches: MutableList<String>

    @Test
    fun `GIVEN an approved code WHEN a paired watch asks THEN tracks and tells the connection`() = runTest {
        // Given
        prepareScenario(
            reply = WatchLinkPhoneReply.APPROVED,
            connectedWatchName = WATCH_NAME,
        )

        // When
        val reply = useCase(CODE)

        // Then
        assertEquals(
            expected = WatchLinkPhoneReply.APPROVED,
            actual = reply,
        )
        assertEquals(
            expected = listOf(CODE),
            actual = answeredCodes,
        )
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "watch_connected" to mapOf("source" to "paired_phone"),
            ),
            actual = trackedEvents,
        )
        assertEquals(
            expected = listOf(WATCH_NAME),
            actual = notifiedWatches,
        )
    }

    @Test
    fun `GIVEN a refused code WHEN a paired watch asks THEN only answers it`() = runTest {
        // Given
        prepareScenario(
            reply = WatchLinkPhoneReply.ACCOUNT_WITHOUT_EMAIL,
            connectedWatchName = null,
        )

        // When
        val reply = useCase(CODE)

        // Then
        assertEquals(
            expected = WatchLinkPhoneReply.ACCOUNT_WITHOUT_EMAIL,
            actual = reply,
        )
        assertEquals(
            expected = emptyList(),
            actual = trackedEvents,
        )
        assertEquals(
            expected = emptyList(),
            actual = notifiedWatches,
        )
    }

    private fun prepareScenario(
        reply: WatchLinkPhoneReply,
        connectedWatchName: String?,
    ) {
        answeredCodes = mutableListOf()
        trackedEvents = mutableListOf()
        notifiedWatches = mutableListOf()
        useCase = AnswerPairedWatchUseCase(
            answerWatchLinkRequest = { code ->
                answeredCodes += code
                WatchLinkPhoneAnswerModel(
                    reply = reply,
                    connectedWatchName = connectedWatchName,
                )
            },
            trackEvent = { name, params -> trackedEvents += name to params },
            watchConnectedNotifier = { watchName -> notifiedWatches += watchName },
        )
    }

    private companion object {
        const val CODE = "K7M2QD"
        const val WATCH_NAME = "Apple Watch"
    }
}
