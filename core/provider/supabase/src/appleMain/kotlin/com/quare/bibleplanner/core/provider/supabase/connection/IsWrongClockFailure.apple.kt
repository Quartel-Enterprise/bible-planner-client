package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.utils.getCauses
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSURLErrorServerCertificateHasBadDate
import platform.Foundation.NSURLErrorServerCertificateNotYetValid

private val wrongClockCodes = listOf(NSURLErrorServerCertificateHasBadDate, NSURLErrorServerCertificateNotYetValid)

internal actual fun Throwable.isWrongClockFailure(): Boolean = getCauses().any { cause ->
    (cause as? DarwinHttpRequestException)?.origin?.code in wrongClockCodes
}
