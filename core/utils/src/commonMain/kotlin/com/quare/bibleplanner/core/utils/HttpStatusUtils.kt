package com.quare.bibleplanner.core.utils

private const val REQUEST_TIMEOUT_STATUS = 408
private const val TOO_MANY_REQUESTS_STATUS = 429
private const val FIRST_SERVER_ERROR_STATUS = 500

// Why: a server that is late, busy or broken says nothing about what it was asked, unlike any other refusal.
fun isTemporaryHttpFailure(statusCode: Int): Boolean = statusCode == REQUEST_TIMEOUT_STATUS ||
    statusCode == TOO_MANY_REQUESTS_STATUS ||
    statusCode >= FIRST_SERVER_ERROR_STATUS
