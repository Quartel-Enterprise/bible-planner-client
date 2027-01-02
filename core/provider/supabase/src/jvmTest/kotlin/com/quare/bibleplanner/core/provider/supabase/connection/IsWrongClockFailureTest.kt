package com.quare.bibleplanner.core.provider.supabase.connection

import kotlinx.io.IOException
import java.security.cert.CertificateExpiredException
import java.security.cert.CertificateNotYetValidException
import kotlin.test.Test
import kotlin.test.assertEquals

internal class IsWrongClockFailureTest {
    @Test
    fun `GIVEN failures of a request WHEN asking for the clock THEN only the dates of a certificate blame it`() {
        // Given
        val failures = listOf(
            IOException("handshake", CertificateExpiredException()),
            IOException("handshake", CertificateNotYetValidException()),
            IOException("Connection reset"),
        )

        // When
        val areOfTheClock = failures.map { failure -> failure.isWrongClockFailure() }

        // Then
        assertEquals(listOf(true, true, false), areOfTheClock)
    }
}
