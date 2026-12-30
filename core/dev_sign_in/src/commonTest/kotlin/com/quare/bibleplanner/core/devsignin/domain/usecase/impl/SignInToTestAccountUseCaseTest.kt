package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import com.quare.bibleplanner.core.devsignin.data.datasource.DevSignInRemoteDataSource
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInRequestDto
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInResponseDto
import com.quare.bibleplanner.core.devsignin.data.repository.DevSignInRepositoryImpl
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class SignInToTestAccountUseCaseTest {
    private lateinit var useCase: SignInToTestAccountUseCase
    private lateinit var remoteDataSource: FakeDevSignInRemoteDataSource

    @Test
    fun `GIVEN the free account WHEN signing in THEN asks for the account named free with the secret`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(TestAccount.FREE)

        // Then
        assertEquals(
            expected = listOf(
                DevSignInRequestDto(
                    secret = SECRET,
                    account = "free",
                ),
            ),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN the Pro account WHEN signing in THEN asks for the account named pro with the secret`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(TestAccount.PRO)

        // Then
        assertEquals(
            expected = listOf(
                DevSignInRequestDto(
                    secret = SECRET,
                    account = "pro",
                ),
            ),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN the token hash of the function WHEN signing in THEN verifies that token hash and succeeds`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = useCase(TestAccount.PRO)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            expected = listOf(TOKEN_HASH),
            actual = remoteDataSource.verifiedTokenHashes,
        )
    }

    @Test
    fun `GIVEN a build that can not sign in WHEN signing in THEN fails without calling the backend`() = runTest {
        // Given
        prepareScenario(isAvailable = false)

        // When
        val result = useCase(TestAccount.FREE)

        // Then
        assertTrue(result.isFailure)
        assertEquals(
            expected = emptyList(),
            actual = remoteDataSource.requests,
        )
        assertEquals(
            expected = emptyList(),
            actual = remoteDataSource.verifiedTokenHashes,
        )
    }

    @Test
    fun `GIVEN a function that refuses WHEN signing in THEN fails with its error and verifies nothing`() = runTest {
        // Given
        prepareScenario(fetchError = IllegalStateException("Unauthorized"))

        // When
        val result = useCase(TestAccount.FREE)

        // Then
        val error = assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(
            expected = "Unauthorized",
            actual = error.message,
        )
        assertEquals(
            expected = emptyList(),
            actual = remoteDataSource.verifiedTokenHashes,
        )
    }

    @Test
    fun `GIVEN a token that Auth refuses WHEN signing in THEN fails with its error`() = runTest {
        // Given
        prepareScenario(signInError = IllegalStateException("Token expired"))

        // When
        val result = useCase(TestAccount.PRO)

        // Then
        val error = assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(
            expected = "Token expired",
            actual = error.message,
        )
    }

    @Test
    fun `GIVEN a cancellation while asking for the token WHEN signing in THEN rethrows it and verifies nothing`() =
        runTest {
            // Given
            prepareScenario(fetchError = CancellationException("cancelled"))

            // When
            val outcome = runCatching { useCase(TestAccount.FREE) }

            // Then
            assertIs<CancellationException>(outcome.exceptionOrNull())
            assertEquals(
                expected = emptyList(),
                actual = remoteDataSource.verifiedTokenHashes,
            )
        }

    @Test
    fun `GIVEN a cancellation while verifying the token WHEN signing in THEN rethrows it`() = runTest {
        // Given
        prepareScenario(signInError = CancellationException("cancelled"))

        // When
        val outcome = runCatching { useCase(TestAccount.FREE) }

        // Then
        assertIs<CancellationException>(outcome.exceptionOrNull())
    }

    private fun prepareScenario(
        isAvailable: Boolean = true,
        fetchError: Throwable? = null,
        signInError: Throwable? = null,
    ) {
        remoteDataSource = FakeDevSignInRemoteDataSource(
            tokenHash = TOKEN_HASH,
            fetchError = fetchError,
            signInError = signInError,
        )
        useCase = SignInToTestAccountUseCase(
            isTestSignInAvailable = { isAvailable },
            secretProvider = { SECRET },
            // Why: the real repository, so these cases also cover what it asks the data source for.
            repository = DevSignInRepositoryImpl(remoteDataSource),
        )
    }

    private companion object {
        const val SECRET = "dev-secret"
        const val TOKEN_HASH = "token-hash"
    }
}

private class FakeDevSignInRemoteDataSource(
    private val tokenHash: String,
    private val fetchError: Throwable?,
    private val signInError: Throwable?,
) : DevSignInRemoteDataSource {
    val requests = mutableListOf<DevSignInRequestDto>()
    val verifiedTokenHashes = mutableListOf<String>()

    override suspend fun fetchSignIn(request: DevSignInRequestDto): DevSignInResponseDto {
        requests += request
        fetchError?.let { throw it }
        return DevSignInResponseDto(tokenHash)
    }

    override suspend fun signIn(tokenHash: String) {
        verifiedTokenHashes += tokenHash
        signInError?.let { throw it }
    }
}
