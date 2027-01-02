package com.quare.bibleplanner.core.provider.supabase.session

private const val REQUEST_TIMEOUT_STATUS = 408
private const val TOO_MANY_REQUESTS_STATUS = 429
private const val FIRST_SERVER_ERROR_STATUS = 500

// Why: a server that is late, busy or broken says nothing about the session, while any other refusal means it was revoked.
fun isTemporaryRefreshFailure(statusCode: Int): Boolean = statusCode == REQUEST_TIMEOUT_STATUS ||
    statusCode == TOO_MANY_REQUESTS_STATUS ||
    statusCode >= FIRST_SERVER_ERROR_STATUS
