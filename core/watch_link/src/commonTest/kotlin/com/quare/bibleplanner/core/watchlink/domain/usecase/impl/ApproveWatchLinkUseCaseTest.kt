package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.fake.FakeWatchLinkRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ApproveWatchLinkUseCaseTest {
    private lateinit var useCase: ApproveWatchLinkUseCase
    private lateinit var repository: FakeWatchLinkRepository

    @Test
    fun `GIVEN the code of a watch WHEN approving it THEN returns the name of the watch`() = runTest {
        // Given
        val approved = WatchLinkApprovalResult.Approved("Pixel Watch 3")
        prepareScenario(approvalResult = approved)

        // When
        val result = useCase(CODE)

        // Then
        assertEquals(
            expected = approved,
            actual = result,
        )
        assertEquals(
            expected = listOf(CODE),
            actual = repository.approvedCodes,
        )
    }

    @Test
    fun `GIVEN a wrong code WHEN approving it THEN returns why it was refused`() = runTest {
        // Given
        val refused = WatchLinkApprovalResult.Refused(WatchLinkApprovalFailure.INVALID_CODE)
        prepareScenario(approvalResult = refused)

        // When
        val result = useCase(CODE)

        // Then
        assertEquals(
            expected = refused,
            actual = result,
        )
    }

    private fun prepareScenario(approvalResult: WatchLinkApprovalResult) {
        repository = FakeWatchLinkRepository(approvalResult = approvalResult)
        useCase = ApproveWatchLinkUseCase(repository)
    }

    private companion object {
        const val CODE = "K7M2QD"
    }
}
