package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.user.domain.BackgroundSession
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneAnswerModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import com.quare.bibleplanner.core.watchlink.domain.usecase.ApproveWatchLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnswerWatchLinkRequestUseCaseTest {
    private lateinit var useCase: AnswerWatchLinkRequestUseCase
    private lateinit var approvedCodes: MutableList<String>
    private lateinit var steps: MutableList<String>
    private lateinit var approvalResult: WatchLinkApprovalResult

    @Test
    fun `GIVEN a signed out phone WHEN a watch asks THEN tells it so`() = runTest {
        // Given
        prepareScenario(isSignedOut = true)

        // When
        val answer = useCase(CODE)

        // Then
        assertEquals(
            expected = answerWithoutWatch(WatchLinkPhoneReply.SIGNED_OUT),
            actual = answer,
        )
    }

    @Test
    fun `GIVEN a signed out phone WHEN a watch asks THEN approves nothing`() = runTest {
        // Given
        prepareScenario(isSignedOut = true)

        // When
        useCase(CODE)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = approvedCodes,
        )
    }

    @Test
    fun `GIVEN a session that cannot be prepared WHEN a watch asks THEN fails without approving`() = runTest {
        // Given
        prepareScenario(isSessionPrepared = false)

        // When
        val answer = useCase(CODE)

        // Then
        assertEquals(
            expected = answerWithoutWatch(WatchLinkPhoneReply.FAILED),
            actual = answer,
        )
        assertEquals(
            expected = emptyList(),
            actual = approvedCodes,
        )
    }

    @Test
    fun `GIVEN a signed in phone WHEN a watch asks THEN prepares the session before approving`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(CODE)

        // Then
        assertEquals(
            expected = listOf(PREPARE_STEP, APPROVE_STEP),
            actual = steps,
        )
    }

    @Test
    fun `GIVEN an approvable code WHEN a watch asks THEN answers approved with the name of the watch`() = runTest {
        // Given
        prepareScenario(approvalResult = WatchLinkApprovalResult.Approved(WATCH_NAME))

        // When
        val answer = useCase(CODE)

        // Then
        assertEquals(
            expected = WatchLinkPhoneAnswerModel(
                reply = WatchLinkPhoneReply.APPROVED,
                connectedWatchName = WATCH_NAME,
            ),
            actual = answer,
        )
        assertEquals(
            expected = listOf(CODE),
            actual = approvedCodes,
        )
    }

    @Test
    fun `GIVEN an account without email WHEN a watch asks THEN says exactly that`() = runTest {
        // Given
        prepareScenario(
            approvalResult = WatchLinkApprovalResult.Refused(WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL),
        )

        // When
        val answer = useCase(CODE)

        // Then
        assertEquals(
            expected = answerWithoutWatch(WatchLinkPhoneReply.ACCOUNT_WITHOUT_EMAIL),
            actual = answer,
        )
    }

    @Test
    fun `GIVEN any other refusal WHEN a watch asks THEN answers that it failed`() = runTest {
        // Given
        val otherFailures = WatchLinkApprovalFailure.entries - WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL
        prepareScenario()

        // When
        val answers = otherFailures.associateWith { failure ->
            approvalResult = WatchLinkApprovalResult.Refused(failure)
            useCase(CODE)
        }

        // Then
        assertEquals(
            expected = otherFailures.associateWith { answerWithoutWatch(WatchLinkPhoneReply.FAILED) },
            actual = answers,
        )
    }

    private fun answerWithoutWatch(reply: WatchLinkPhoneReply): WatchLinkPhoneAnswerModel = WatchLinkPhoneAnswerModel(
        reply = reply,
        connectedWatchName = null,
    )

    private fun prepareScenario(
        isSignedOut: Boolean = false,
        isSessionPrepared: Boolean = true,
        approvalResult: WatchLinkApprovalResult = WatchLinkApprovalResult.Approved(WATCH_NAME),
    ) {
        approvedCodes = mutableListOf()
        steps = mutableListOf()
        this.approvalResult = approvalResult
        useCase = AnswerWatchLinkRequestUseCase(
            isSignedOut = { isSignedOut },
            backgroundSession = FakeBackgroundSession(
                isPrepared = isSessionPrepared,
                onPrepare = { steps += PREPARE_STEP },
            ),
            approveWatchLink = ApproveWatchLink { code ->
                steps += APPROVE_STEP
                approvedCodes += code
                this.approvalResult
            },
        )
    }

    private companion object {
        const val CODE = "K7M2QD"
        const val WATCH_NAME = "Pixel Watch 3"
        const val PREPARE_STEP = "prepare"
        const val APPROVE_STEP = "approve"
    }
}

private class FakeBackgroundSession(
    private val isPrepared: Boolean,
    private val onPrepare: () -> Unit,
) : BackgroundSession {
    override suspend fun prepare(): Boolean {
        onPrepare()
        return isPrepared
    }

    override fun isHeld(): Boolean = isPrepared

    override fun observeIsHeld(): Flow<Boolean> = flowOf(isPrepared)
}
