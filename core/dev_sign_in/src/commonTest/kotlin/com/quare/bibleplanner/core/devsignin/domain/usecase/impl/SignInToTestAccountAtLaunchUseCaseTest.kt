package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class SignInToTestAccountAtLaunchUseCaseTest {
    private lateinit var useCase: SignInToTestAccountAtLaunchUseCase
    private lateinit var applicationScope: ApplicationScope
    private lateinit var startedSignIns: List<TestAccount>
    private lateinit var finishedSignIns: List<TestAccount>

    @Test
    fun `GIVEN the name free WHEN launching THEN signs in to the free account`() = runTest {
        // Given
        prepareScenario()
        val accountName = "free"

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(TestAccount.FREE),
            actual = finishedSignIns,
        )
    }

    @Test
    fun `GIVEN the name pro WHEN launching THEN signs in to the Pro account`() = runTest {
        // Given
        prepareScenario()
        val accountName = "pro"

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(TestAccount.PRO),
            actual = finishedSignIns,
        )
    }

    @Test
    fun `GIVEN the name in upper case WHEN launching THEN signs in to that account`() = runTest {
        // Given
        prepareScenario()
        val accountName = "PRO"

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(TestAccount.PRO),
            actual = finishedSignIns,
        )
    }

    @Test
    fun `GIVEN the name in mixed case WHEN launching THEN signs in to that account`() = runTest {
        // Given
        prepareScenario()
        val accountName = "Free"

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(TestAccount.FREE),
            actual = finishedSignIns,
        )
    }

    @Test
    fun `GIVEN no name WHEN launching THEN starts no sign-in`() = runTest {
        // Given
        prepareScenario()
        val accountName: String? = null

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = startedSignIns,
        )
    }

    @Test
    fun `GIVEN an empty name WHEN launching THEN starts no sign-in`() = runTest {
        // Given
        prepareScenario()
        val accountName = ""

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = startedSignIns,
        )
    }

    @Test
    fun `GIVEN a name that is no account WHEN launching THEN starts no sign-in`() = runTest {
        // Given
        prepareScenario()
        val accountName = "admin"

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = startedSignIns,
        )
    }

    @Test
    fun `GIVEN an account name followed by a space WHEN launching THEN starts no sign-in`() = runTest {
        // Given
        prepareScenario()
        val accountName = "pro "

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = startedSignIns,
        )
    }

    @Test
    fun `GIVEN a build without the test sign-in WHEN launching with an account name THEN starts no sign-in`() =
        runTest {
            // Given
            prepareScenario(isAvailable = false)
            val accountName = "pro"

            // When
            useCase(accountName)
            runCurrent()

            // Then
            assertEquals(
                expected = emptyList(),
                actual = startedSignIns,
            )
        }

    @Test
    fun `GIVEN a sign-in that takes long WHEN launching THEN returns to the caller while it still runs`() = runTest {
        // Given
        val signInGate = CompletableDeferred<Unit>()
        prepareScenario(signInGate = signInGate)
        val accountName = "free"

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(TestAccount.FREE),
            actual = startedSignIns,
        )
        assertEquals(
            expected = emptyList(),
            actual = finishedSignIns,
        )
    }

    @Test
    fun `GIVEN a sign-in that fails WHEN launching THEN the application scope keeps running`() = runTest {
        // Given
        prepareScenario(signInResult = Result.failure(IllegalStateException("Unauthorized")))
        val accountName = "pro"

        // When
        val outcome = runCatching {
            useCase(accountName)
            runCurrent()
        }

        // Then
        assertTrue(outcome.isSuccess)
        assertTrue(applicationScope.isActive)
        assertEquals(
            expected = listOf(TestAccount.PRO),
            actual = finishedSignIns,
        )
    }

    @Test
    fun `GIVEN an account already signed in WHEN launching with a valid name THEN starts no sign-in`() = runTest {
        // Given
        prepareScenario(isSignedOut = false)
        val accountName = "pro"

        // When
        useCase(accountName)
        runCurrent()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = startedSignIns,
        )
    }

    @Test
    fun `GIVEN a launch still signing in WHEN launching again THEN the second waits for the first`() = runTest {
        // Given
        prepareScenario(signInGate = CompletableDeferred())
        useCase("free")
        runCurrent()

        // When
        useCase("pro")
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(TestAccount.FREE),
            actual = startedSignIns,
        )
    }

    private fun TestScope.prepareScenario(
        isAvailable: Boolean = true,
        isSignedOut: Boolean = true,
        signInResult: Result<Unit> = Result.success(Unit),
        signInGate: CompletableDeferred<Unit>? = null,
    ) {
        val started = mutableListOf<TestAccount>()
        val finished = mutableListOf<TestAccount>()
        startedSignIns = started
        finishedSignIns = finished
        applicationScope = ApplicationScope(backgroundScope)
        useCase = SignInToTestAccountAtLaunchUseCase(
            isTestSignInAvailable = { isAvailable },
            signInToTestAccount = { account ->
                started += account
                signInGate?.await()
                finished += account
                signInResult
            },
            isSignedOut = { isSignedOut },
            applicationScope = applicationScope,
        )
    }
}
