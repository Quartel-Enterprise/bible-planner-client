package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import com.quare.bibleplanner.core.devsignin.data.datasource.DevSignInRemoteDataSource
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInRequestDto
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInResponseDto
import com.quare.bibleplanner.core.devsignin.data.repository.DevSignInRepositoryImpl
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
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

    @Test
    fun `GIVEN nobody signed in WHEN signing in only if signed out THEN signs in to the account`() = runTest {
        // Given
        prepareScenario(isSignedOut = true)

        // When
        val result = useCase.ifSignedOut(TestAccount.PRO)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            expected = listOf(TOKEN_HASH),
            actual = remoteDataSource.verifiedTokenHashes,
        )
    }

    @Test
    fun `GIVEN an account signed in WHEN signing in only if signed out THEN asks the backend for nothing`() = runTest {
        // Given
        prepareScenario(isSignedOut = false)

        // When
        val result = useCase.ifSignedOut(TestAccount.PRO)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            expected = emptyList(),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN an account signed in WHEN signing in THEN signs in to the test account over it`() = runTest {
        // Given
        prepareScenario(isSignedOut = false)

        // When
        useCase(TestAccount.FREE)

        // Then
        assertEquals(
            expected = listOf(TOKEN_HASH),
            actual = remoteDataSource.verifiedTokenHashes,
        )
    }

    @Test
    fun `GIVEN a sign-in waiting for its token WHEN its caller is cancelled THEN the sign-in still finishes`() =
        runTest {
            // Given
            val fetchGate = CompletableDeferred<Unit>()
            prepareScenario(fetchGate = fetchGate)
            val caller = launch { useCase(TestAccount.PRO) }
            runCurrent()

            // When
            caller.cancel()
            fetchGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(TOKEN_HASH),
                actual = remoteDataSource.verifiedTokenHashes,
            )
        }

    @Test
    fun `GIVEN a sign-in still running WHEN another one is asked for THEN it waits for the first`() = runTest {
        // Given
        val fetchGate = CompletableDeferred<Unit>()
        prepareScenario(fetchGate = fetchGate)
        launch { useCase(TestAccount.FREE) }
        runCurrent()

        // When
        launch { useCase(TestAccount.PRO) }
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("free"),
            actual = remoteDataSource.requests.map { it.account },
        )
        fetchGate.complete(Unit)
    }

    private fun TestScope.prepareScenario(
        isAvailable: Boolean = true,
        isSignedOut: Boolean = true,
        fetchGate: CompletableDeferred<Unit>? = null,
        fetchError: Throwable? = null,
        signInError: Throwable? = null,
    ) {
        remoteDataSource = FakeDevSignInRemoteDataSource(
            tokenHash = TOKEN_HASH,
            fetchError = fetchError,
            signInError = signInError,
            fetchGate = fetchGate,
        )
        useCase = SignInToTestAccountUseCase(
            isTestSignInAvailable = { isAvailable },
            secretProvider = { SECRET },
            // Why: the real repository, so these cases also cover what it asks the data source for.
            repository = DevSignInRepositoryImpl(remoteDataSource),
            isSignedOut = { isSignedOut },
            applicationScope = ApplicationScope(backgroundScope),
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
    private val fetchGate: CompletableDeferred<Unit>?,
) : DevSignInRemoteDataSource {
    val requests = mutableListOf<DevSignInRequestDto>()
    val verifiedTokenHashes = mutableListOf<String>()

    override suspend fun fetchSignIn(request: DevSignInRequestDto): DevSignInResponseDto {
        requests += request
        fetchGate?.await()
        fetchError?.let { throw it }
        return DevSignInResponseDto(tokenHash)
    }

    override suspend fun signIn(tokenHash: String) {
        verifiedTokenHashes += tokenHash
        signInError?.let { throw it }
    }
}
