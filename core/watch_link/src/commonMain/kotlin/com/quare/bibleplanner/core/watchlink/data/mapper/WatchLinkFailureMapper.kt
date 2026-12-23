package com.quare.bibleplanner.core.watchlink.data.mapper

import com.quare.bibleplanner.core.provider.supabase.readBodyField
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

internal class WatchLinkFailureMapper {
    private val clientErrorStatuses: IntRange = 400..499

    fun toApprovalFailure(throwable: Throwable): WatchLinkApprovalFailure = when {
        throwable is RestException -> when (throwable.readBodyField(CODE_FIELD)) {
            INVALID_CODE -> WatchLinkApprovalFailure.INVALID_CODE
            TOO_MANY_ATTEMPTS -> WatchLinkApprovalFailure.TOO_MANY_ATTEMPTS
            ACCOUNT_WITHOUT_EMAIL -> WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL
            else -> WatchLinkApprovalFailure.UNAVAILABLE
        }

        isNoConnection(throwable) -> WatchLinkApprovalFailure.NO_CONNECTION

        else -> WatchLinkApprovalFailure.UNAVAILABLE
    }

    fun isLinkExpired(throwable: Throwable): Boolean =
        throwable is RestException && throwable.readBodyField(CODE_FIELD) == LINK_EXPIRED

    // Why: a request that runs out of time reached a server that answered too slowly, not a missing connection.
    fun isNoConnection(throwable: Throwable): Boolean = when (throwable) {
        is HttpRequestTimeoutException -> false
        is HttpRequestException, is IOException -> true
        else -> false
    }

    // Why: a refused token (4xx) is spent or wrong for good, unlike a rate limit or a server error.
    fun isSignInRefused(throwable: Throwable): Boolean = throwable is RestException &&
        throwable.statusCode in clientErrorStatuses &&
        throwable.statusCode != TOO_MANY_REQUESTS_STATUS

    private companion object {
        const val CODE_FIELD = "code"
        const val INVALID_CODE = "INVALID_CODE"
        const val TOO_MANY_ATTEMPTS = "TOO_MANY_ATTEMPTS"
        const val ACCOUNT_WITHOUT_EMAIL = "ACCOUNT_WITHOUT_EMAIL"
        const val LINK_EXPIRED = "LINK_EXPIRED"
        const val TOO_MANY_REQUESTS_STATUS = 429
    }
}
