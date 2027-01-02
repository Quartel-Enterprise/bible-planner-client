package com.quare.bibleplanner.core.provider.supabase.connection

import java.security.cert.CertificateExpiredException
import java.security.cert.CertificateNotYetValidException

internal actual fun Throwable.isWrongClockFailure(): Boolean = generateSequence(this) { it.cause }
    .take(MAX_CAUSES)
    .any { it is CertificateExpiredException || it is CertificateNotYetValidException }

private const val MAX_CAUSES = 10
