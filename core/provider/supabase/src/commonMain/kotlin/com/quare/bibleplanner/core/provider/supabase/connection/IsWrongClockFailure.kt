package com.quare.bibleplanner.core.provider.supabase.connection

/*
 * Why: a certificate outside its dates is the device's clock in practice, since the server's is renewed months ahead.
 */
internal expect fun Throwable.isWrongClockFailure(): Boolean
