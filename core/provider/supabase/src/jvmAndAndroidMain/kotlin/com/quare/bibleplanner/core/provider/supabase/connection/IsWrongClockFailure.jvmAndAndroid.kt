package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.utils.getCauses
import java.security.cert.CertificateExpiredException
import java.security.cert.CertificateNotYetValidException

internal actual fun Throwable.isWrongClockFailure(): Boolean = getCauses().any { cause ->
    cause is CertificateExpiredException || cause is CertificateNotYetValidException
}
