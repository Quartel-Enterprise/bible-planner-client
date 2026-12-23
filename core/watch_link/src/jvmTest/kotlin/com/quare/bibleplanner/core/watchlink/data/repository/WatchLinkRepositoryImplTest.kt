package com.quare.bibleplanner.core.watchlink.data.repository

import com.quare.bibleplanner.core.devices.domain.model.CurrentDeviceModel
import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import com.quare.bibleplanner.core.watchlink.data.datasource.WatchLinkRemoteDataSource
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartResponseDto
import com.quare.bibleplanner.core.watchlink.data.mapper.WatchLinkFailureMapper
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPollResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkSignInResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult
import com.quare.bibleplanner.core.watchlink.fake.createRestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class WatchLinkRepositoryImplTest {
    private val offline = IOException("Unable to resolve host")
    private val cancellation = CancellationException("The screen was closed")
    private lateinit var repository: WatchLinkRepositoryImpl
    private lateinit var remoteDataSource: FakeWatchLinkRemoteDataSource

    @Test
    fun `GIVEN a watch WHEN starting a link THEN describes the watch and returns the link of the server`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = repository.start()

        // Then
        assertEquals(
            expected = WatchLinkStartResult.Started(
                WatchLinkModel(
                    code = CODE,
                    pollToken = POLL_TOKEN,
                    expiresIn = 5.minutes,
                    pollInterval = 3.seconds,
                ),
            ),
            actual = result,
        )
        assertEquals(
            expected = listOf<Any>(
                WatchLinkStartRequestDto(
                    deviceName = DEVICE_NAME,
                    platform = PLATFORM,
                ),
            ),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN no network WHEN starting a link THEN there is no connection`() = runTest {
        // Given
        prepareScenario(failure = offline)

        // When
        val result = repository.start()

        // Then
        assertEquals(
            expected = WatchLinkStartResult.NoConnection,
            actual = result,
        )
    }

    @Test
    fun `GIVEN too many codes asked WHEN starting a link THEN it fails`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.TooManyRequests,
                body = """{"error":"Too many codes requested","code":"TOO_MANY_REQUESTS"}""",
            ),
        )

        // When
        val result = repository.start()

        // Then
        assertEquals(
            expected = WatchLinkStartResult.Failed,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a cancelled request WHEN starting a link THEN the cancellation goes on`() = runTest {
        // Given
        prepareScenario(failure = cancellation)

        // When
        val result = runCatching { repository.start() }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a code nobody approved yet WHEN polling THEN it is pending`() = runTest {
        // Given
        prepareScenario(tokenHash = null)

        // When
        val result = repository.fetchPollResult(POLL_TOKEN)

        // Then
        assertEquals(
            expected = WatchLinkPollResult.Pending,
            actual = result,
        )
    }

    @Test
    fun `GIVEN an approved code WHEN polling THEN returns the token to sign in with`() = runTest {
        // Given
        prepareScenario(tokenHash = TOKEN_HASH)

        // When
        val result = repository.fetchPollResult(POLL_TOKEN)

        // Then
        assertEquals(
            expected = WatchLinkPollResult.Approved(TOKEN_HASH),
            actual = result,
        )
        assertEquals(
            expected = listOf<Any>(WatchLinkExchangeRequestDto(POLL_TOKEN)),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN a link that is gone WHEN polling THEN it expired`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.Gone,
                body = """{"error":"This code expired or was already used","code":"LINK_EXPIRED"}""",
            ),
        )

        // When
        val result = repository.fetchPollResult(POLL_TOKEN)

        // Then
        assertEquals(
            expected = WatchLinkPollResult.Expired,
            actual = result,
        )
    }

    @Test
    fun `GIVEN no network WHEN polling THEN only that poll failed`() = runTest {
        // Given
        prepareScenario(failure = offline)

        // When
        val result = repository.fetchPollResult(POLL_TOKEN)

        // Then
        assertEquals(
            expected = WatchLinkPollResult.Failed,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a server error WHEN polling THEN only that poll failed`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.InternalServerError,
                body = "Internal Server Error",
            ),
        )

        // When
        val result = repository.fetchPollResult(POLL_TOKEN)

        // Then
        assertEquals(
            expected = WatchLinkPollResult.Failed,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a cancelled request WHEN polling THEN the cancellation goes on`() = runTest {
        // Given
        prepareScenario(failure = cancellation)

        // When
        val result = runCatching { repository.fetchPollResult(POLL_TOKEN) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a good token WHEN signing in THEN the watch is signed in with it`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = repository.signIn(TOKEN_HASH)

        // Then
        assertEquals(
            expected = WatchLinkSignInResult.SIGNED_IN,
            actual = result,
        )
        assertEquals(
            expected = listOf<Any>(TOKEN_HASH),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN a token the server refuses WHEN signing in THEN it is refused`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.Forbidden,
                body = "otp_expired",
            ),
        )

        // When
        val result = repository.signIn(TOKEN_HASH)

        // Then
        assertEquals(
            expected = WatchLinkSignInResult.REFUSED,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a rate limit WHEN signing in THEN it is unavailable for now`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.TooManyRequests,
                body = "over_request_rate_limit",
            ),
        )

        // When
        val result = repository.signIn(TOKEN_HASH)

        // Then
        assertEquals(
            expected = WatchLinkSignInResult.UNAVAILABLE,
            actual = result,
        )
    }

    @Test
    fun `GIVEN no network WHEN signing in THEN it is unavailable for now`() = runTest {
        // Given
        prepareScenario(failure = offline)

        // When
        val result = repository.signIn(TOKEN_HASH)

        // Then
        assertEquals(
            expected = WatchLinkSignInResult.UNAVAILABLE,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a cancelled request WHEN signing in THEN the cancellation goes on`() = runTest {
        // Given
        prepareScenario(failure = cancellation)

        // When
        val result = runCatching { repository.signIn(TOKEN_HASH) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN the code of a watch WHEN approving it THEN returns the name of the watch`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = repository.fetchApproval(CODE)

        // Then
        assertEquals(
            expected = WatchLinkApprovalResult.Approved(DEVICE_NAME),
            actual = result,
        )
        assertEquals(
            expected = listOf<Any>(WatchLinkApproveRequestDto(CODE)),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN a wrong code WHEN approving it THEN it is refused as invalid`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.NotFound,
                body = """{"error":"Wrong or expired code","code":"INVALID_CODE"}""",
            ),
        )

        // When
        val result = repository.fetchApproval(CODE)

        // Then
        assertEquals(
            expected = WatchLinkApprovalResult.Refused(WatchLinkApprovalFailure.INVALID_CODE),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a server error WHEN approving a code THEN it is refused as unavailable`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.InternalServerError,
                body = "Internal Server Error",
            ),
        )

        // When
        val result = repository.fetchApproval(CODE)

        // Then
        assertEquals(
            expected = WatchLinkApprovalResult.Refused(WatchLinkApprovalFailure.UNAVAILABLE),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a cancelled request WHEN approving a code THEN the cancellation goes on`() = runTest {
        // Given
        prepareScenario(failure = cancellation)

        // When
        val result = runCatching { repository.fetchApproval(CODE) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    private fun prepareScenario(
        failure: Throwable? = null,
        tokenHash: String? = null,
    ) {
        remoteDataSource = FakeWatchLinkRemoteDataSource(
            failure = failure,
            tokenHash = tokenHash,
        )
        repository = WatchLinkRepositoryImpl(
            remoteDataSource = remoteDataSource,
            getCurrentDevice = {
                CurrentDeviceModel(
                    name = DEVICE_NAME,
                    platform = PLATFORM,
                    formFactor = DeviceFormFactor.WATCH,
                )
            },
            failureMapper = WatchLinkFailureMapper(),
        )
    }

    private companion object {
        const val CODE = "K7M2QD"
        const val POLL_TOKEN = "poll-token"
        const val TOKEN_HASH = "token-hash"
        const val DEVICE_NAME = "Pixel Watch 3"
        const val PLATFORM = "wearos"
    }
}

private class FakeWatchLinkRemoteDataSource(
    private val failure: Throwable?,
    private val tokenHash: String?,
) : WatchLinkRemoteDataSource {
    val requests = mutableListOf<Any>()

    override suspend fun start(request: WatchLinkStartRequestDto): WatchLinkStartResponseDto {
        record(request)
        return WatchLinkStartResponseDto(
            code = "K7M2QD",
            pollToken = "poll-token",
            expiresInSeconds = 300,
            pollIntervalSeconds = 3,
        )
    }

    override suspend fun fetchApproval(request: WatchLinkApproveRequestDto): WatchLinkApproveResponseDto {
        record(request)
        return WatchLinkApproveResponseDto("Pixel Watch 3")
    }

    override suspend fun fetchExchange(request: WatchLinkExchangeRequestDto): WatchLinkExchangeResponseDto {
        record(request)
        return WatchLinkExchangeResponseDto(tokenHash)
    }

    override suspend fun signIn(tokenHash: String) {
        record(tokenHash)
    }

    private fun record(request: Any) {
        requests += request
        failure?.let { throw it }
    }
}
