package com.quare.bibleplanner.feature.login.presentation.mapper

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ThrowableToLoginErrorMapperTest {
    private val failure = IllegalStateException("boom")
    private lateinit var mapper: ThrowableToLoginErrorMapper

    @Test
    fun `GIVEN a server in trouble WHEN mapping THEN returns the server error`() = runTest {
        // Given
        prepareScenario(cause = ConnectionFailureCause.SERVER)

        // When
        val error = mapper(failure)

        // Then
        assertEquals(LoginError.SERVER, error)
    }

    @Test
    fun `GIVEN a device with no network WHEN mapping THEN returns a connection error`() = runTest {
        // Given
        prepareScenario(cause = ConnectionFailureCause.OFFLINE)

        // When
        val error = mapper(failure)

        // Then
        assertEquals(LoginError.CONNECTION, error)
    }

    @Test
    fun `GIVEN a request nobody answered WHEN mapping THEN blames no side`() = runTest {
        // Given
        prepareScenario(cause = ConnectionFailureCause.UNCONFIRMED)

        // When
        val error = mapper(failure)

        // Then
        assertEquals(LoginError.UNCONFIRMED, error)
    }

    @Test
    fun `GIVEN the provider returned no email WHEN mapping THEN asks for the email over the server error`() = runTest {
        // Given
        prepareScenario(cause = ConnectionFailureCause.SERVER)

        // When
        val error = mapper(IllegalStateException("error getting user email from external provider"))

        // Then
        assertEquals(LoginError.EMAIL_REQUIRED, error)
    }

    @Test
    fun `GIVEN a failure that is not from the connection WHEN mapping THEN returns a generic error`() = runTest {
        // Given
        prepareScenario(cause = null)

        // When
        val error = mapper(failure)

        // Then
        assertEquals(LoginError.GENERIC, error)
    }

    @Test
    fun `GIVEN no throwable WHEN mapping THEN returns a generic error`() = runTest {
        // Given
        prepareScenario(cause = ConnectionFailureCause.SERVER)

        // When
        val error = mapper(null)

        // Then
        assertEquals(LoginError.GENERIC, error)
    }

    @Test
    fun `GIVEN a device offline WHEN a sign-in got no answer THEN says there is no connection`() = runTest {
        // Given
        prepareScenario(cause = ConnectionFailureCause.OFFLINE)

        // When
        val error = mapper.findMissingAnswerError()

        // Then
        assertEquals(LoginError.CONNECTION, error)
    }

    private fun prepareScenario(cause: ConnectionFailureCause?) {
        mapper = ThrowableToLoginErrorMapper(
            findConnectionFailureCause = { cause },
            diagnoseMissingAnswer = { checkNotNull(cause) },
        )
    }
}
