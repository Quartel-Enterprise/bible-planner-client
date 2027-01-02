package com.quare.bibleplanner.core.provider.supabase.connection

import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSURLErrorServerCertificateHasBadDate
import platform.Foundation.NSURLErrorServerCertificateNotYetValid

internal actual fun Throwable.isWrongClockFailure(): Boolean {
    val code = (this as? DarwinHttpRequestException)?.origin?.code
    return code == NSURLErrorServerCertificateHasBadDate || code == NSURLErrorServerCertificateNotYetValid
}
