package com.quare.bibleplanner.feature.testertools.data.repository

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsRequestDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsResponseDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterQuotaUsageDto
import com.quare.bibleplanner.feature.testertools.data.mapper.TesterActionsMapper
import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionFailure
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal class TesterActionsRepositoryImplTest {
    private lateinit var repository: TesterActionsRepositoryImpl
    private lateinit var requests: MutableList<TesterActionsRequestDto>

    @Test
    fun `GIVEN a device three hours behind UTC WHEN reading the allowances THEN asks for the status with its offset`() =
        runTest {
            // Given
            prepareScenario(utcOffsetMinutes = -180)

            // When
            repository.run(TesterAction.ReadStatus)

            // Then
            assertRequest(
                action = "status",
                quota = null,
                utcOffsetMinutes = -180,
            )
        }

    @Test
    fun `GIVEN a device five hours and a half ahead of UTC WHEN spending an allowance THEN sends its offset`() =
        runTest {
            // Given
            prepareScenario(utcOffsetMinutes = 330)

            // When
            repository.run(TesterAction.Exhaust(TesterQuota.CHAPTER_LISTENING))

            // Then
            assertRequest(
                action = "exhaust",
                quota = "chapter_listening",
                utcOffsetMinutes = 330,
            )
        }

    @Test
    fun `GIVEN a test account WHEN clearing one allowance THEN asks the server to reset that one`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.run(TesterAction.Reset(TesterQuota.DAY_STUDY))

        // Then
        assertRequest(
            action = "reset",
            quota = "day_study",
            utcOffsetMinutes = 0,
        )
    }

    @Test
    fun `GIVEN a test account WHEN clearing every allowance THEN asks the server to reset all`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.run(TesterAction.ResetAll)

        // Then
        assertRequest(
            action = "reset",
            quota = "all",
            utcOffsetMinutes = 0,
        )
    }

    @Test
    fun `GIVEN the server answers the allowances WHEN running an action THEN it is done with what it answered`() =
        runTest {
            // Given
            prepareScenario(
                answer = {
                    TesterActionsResponseDto(
                        isPro = false,
                        quotas = listOf(
                            TesterQuotaUsageDto(
                                quota = "day_study",
                                used = 1,
                                limit = 3,
                            ),
                            TesterQuotaUsageDto(
                                quota = "chat",
                                used = 10,
                                limit = 10,
                            ),
                        ),
                    )
                },
            )

            // When
            val result = repository.run(TesterAction.Exhaust(TesterQuota.CHAT))

            // Then
            assertEquals(
                expected = TesterActionResult.Done(
                    isProAccount = false,
                    quotas = listOf(
                        TesterQuotaUsageModel(
                            quota = TesterQuota.DAY_STUDY,
                            used = 1,
                            limit = 3,
                        ),
                        TesterQuotaUsageModel(
                            quota = TesterQuota.CHAT,
                            used = 10,
                            limit = 10,
                        ),
                    ),
                ),
                actual = result,
            )
        }

    @Test
    fun `GIVEN the server says the account is Pro WHEN reading the allowances THEN it is done as a Pro account`() =
        runTest {
            // Given
            prepareScenario(
                answer = {
                    TesterActionsResponseDto(
                        isPro = true,
                        quotas = listOf(
                            TesterQuotaUsageDto(
                                quota = "chapter_study",
                                used = 2,
                                limit = 2,
                            ),
                        ),
                    )
                },
            )

            // When
            val result = repository.run(TesterAction.ReadStatus)

            // Then
            assertEquals(
                expected = TesterActionResult.Done(
                    isProAccount = true,
                    quotas = listOf(
                        TesterQuotaUsageModel(
                            quota = TesterQuota.CHAPTER_STUDY,
                            used = 2,
                            limit = 2,
                        ),
                    ),
                ),
                actual = result,
            )
        }

    @Test
    fun `GIVEN the server says a Pro account has no allowance WHEN running an action THEN it is still done as Pro`() =
        runTest {
            // Given
            prepareScenario(
                answer = {
                    TesterActionsResponseDto(
                        isPro = true,
                        quotas = emptyList(),
                    )
                },
            )

            // When
            val result = repository.run(TesterAction.ResetAll)

            // Then
            assertEquals(
                expected = TesterActionResult.Done(
                    isProAccount = true,
                    quotas = emptyList(),
                ),
                actual = result,
            )
        }

    @Test
    fun `GIVEN a newer server with an allowance this build ignores WHEN reading THEN the rest still shows`() = runTest {
        // Given
        prepareScenario(
            answer = {
                TesterActionsResponseDto(
                    isPro = false,
                    quotas = listOf(
                        TesterQuotaUsageDto(
                            quota = "sermon_notes",
                            used = 1,
                            limit = 2,
                        ),
                        TesterQuotaUsageDto(
                            quota = "rewarded_study",
                            used = 0,
                            limit = 4,
                        ),
                    ),
                )
            },
        )

        // When
        val result = repository.run(TesterAction.ReadStatus)

        // Then
        assertEquals(
            expected = TesterActionResult.Done(
                isProAccount = false,
                quotas = listOf(
                    TesterQuotaUsageModel(
                        quota = TesterQuota.REWARDED_STUDY,
                        used = 0,
                        limit = 4,
                    ),
                ),
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN no connection WHEN running an action THEN it is refused for the missing connection`() = runTest {
        // Given
        prepareScenario(
            answer = {
                throw HttpRequestException(
                    message = "Unable to resolve host",
                    request = HttpRequestBuilder(),
                )
            },
        )

        // When
        val result = repository.run(TesterAction.ResetAll)

        // Then
        assertEquals(
            expected = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a connection that drops WHEN running an action THEN it is refused for the missing connection`() =
        runTest {
            // Given
            prepareScenario(answer = { throw IOException("Connection reset") })

            // When
            val result = repository.run(TesterAction.ReadStatus)

            // Then
            assertEquals(
                expected = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION),
                actual = result,
            )
        }

    @Test
    fun `GIVEN a server too slow to answer WHEN running an action THEN it is refused as unavailable`() = runTest {
        // Given
        prepareScenario(
            answer = {
                throw HttpRequestTimeoutException(
                    url = "https://project.supabase.co/functions/v1/tester-actions",
                    timeoutMillis = 10_000L,
                )
            },
        )

        // When
        val result = repository.run(TesterAction.ReadStatus)

        // Then
        assertEquals(
            expected = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an answer that can not be read WHEN running an action THEN it is refused as unavailable`() = runTest {
        // Given
        prepareScenario(answer = { throw IllegalStateException("Unexpected JSON token") })

        // When
        val result = repository.run(TesterAction.Reset(TesterQuota.CHAT))

        // Then
        assertEquals(
            expected = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE),
            actual = result,
        )
    }

    private fun assertRequest(
        action: String,
        quota: String?,
        utcOffsetMinutes: Int,
    ) {
        assertEquals(
            expected = listOf(
                TesterActionsRequestDto(
                    action = action,
                    quota = quota,
                    utcOffsetMinutes = utcOffsetMinutes,
                ),
            ),
            actual = requests,
        )
    }

    private fun prepareScenario(
        utcOffsetMinutes: Int = 0,
        answer: () -> TesterActionsResponseDto = {
            TesterActionsResponseDto(
                isPro = false,
                quotas = emptyList(),
            )
        },
    ) {
        requests = mutableListOf()
        val recorded = requests
        repository = TesterActionsRepositoryImpl(
            remoteDataSource = { request ->
                recorded += request
                answer()
            },
            mapper = TesterActionsMapper(),
            dateProvider = ListeningDateProvider(
                currentTimestampProvider = { NOW },
                localDateTimeProvider = { timestamp ->
                    (Instant.fromEpochMilliseconds(timestamp) + utcOffsetMinutes.minutes).toLocalDateTime(TimeZone.UTC)
                },
            ),
        )
    }

    private companion object {
        const val NOW = 1_798_632_000_000L
    }
}
