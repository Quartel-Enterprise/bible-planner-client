package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.utils.isTemporaryHttpFailure
import io.ktor.http.Url

private const val TOO_MANY_REQUESTS_STATUS = 429
private const val FUNCTIONS_PATH_PREFIX = "/functions/"

// Why: a function answers 429 to one person who asked too much, while elsewhere it is the project that is overloaded.
internal fun isServerTrouble(
    url: Url,
    status: Int,
): Boolean = isTemporaryHttpFailure(status) &&
    !(status == TOO_MANY_REQUESTS_STATUS && url.encodedPath.startsWith(FUNCTIONS_PATH_PREFIX))
