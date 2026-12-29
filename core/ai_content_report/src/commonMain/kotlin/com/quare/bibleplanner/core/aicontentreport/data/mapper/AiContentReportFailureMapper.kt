package com.quare.bibleplanner.core.aicontentreport.data.mapper

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.provider.supabase.isUnauthorized
import com.quare.bibleplanner.core.provider.supabase.readBodyField
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

internal class AiContentReportFailureMapper {
    fun map(throwable: Throwable): AiContentReportFailure = when (throwable) {
        is NotSignedInException -> AiContentReportFailure.SessionEnded

        is RestException -> mapRefusal(throwable)

        // Why: a request that runs out of time reached a server that answered too slowly, not a missing connection.
        is HttpRequestTimeoutException -> AiContentReportFailure.Unavailable

        is HttpRequestException, is IOException -> AiContentReportFailure.NoConnection

        else -> AiContentReportFailure.Unavailable
    }

    private fun mapRefusal(exception: RestException): AiContentReportFailure = when {
        exception.readBodyField(CODE_FIELD) == LIMIT_REACHED -> AiContentReportFailure.LimitReached(
            dailyLimit = exception.readBodyField(DAILY_LIMIT_FIELD)?.toIntOrNull() ?: DEFAULT_DAILY_LIMIT,
        )

        exception.isUnauthorized -> AiContentReportFailure.SessionEnded

        else -> AiContentReportFailure.Unavailable
    }

    private companion object {
        const val CODE_FIELD = "code"
        const val DAILY_LIMIT_FIELD = "daily_limit"
        const val LIMIT_REACHED = "REPORT_LIMIT_REACHED"
        const val DEFAULT_DAILY_LIMIT = 10
    }
}
