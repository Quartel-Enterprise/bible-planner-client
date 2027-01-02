package com.quare.bibleplanner.core.provider.supabase.connection

private val serverErrorStatuses = 500..599
private const val TOO_MANY_REQUESTS_STATUS = 429

// Why: an overloaded project also answers 429 (Storage did in an outage), so it reads as the server's side too.
internal fun isServerTroubleStatus(statusCode: Int): Boolean =
    statusCode in serverErrorStatuses || statusCode == TOO_MANY_REQUESTS_STATUS
