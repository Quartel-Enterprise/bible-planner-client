package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.utils.getCauses
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import kotlinx.cinterop.UnsafeNumber
import platform.Foundation.NSURLErrorServerCertificateHasBadDate
import platform.Foundation.NSURLErrorServerCertificateNotYetValid

// Why: these numbers have another size on the watch; they are only compared with each other, never stored or passed on.
@OptIn(UnsafeNumber::class)
internal actual fun Throwable.isWrongClockFailure(): Boolean = getCauses().any { cause ->
    val code = (cause as? DarwinHttpRequestException)?.origin?.code
    code == NSURLErrorServerCertificateHasBadDate || code == NSURLErrorServerCertificateNotYetValid
}
