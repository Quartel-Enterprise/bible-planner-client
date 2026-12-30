package com.quare.bibleplanner.feature.testertools.data.mapper

import com.quare.bibleplanner.core.provider.supabase.readBodyField
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsRequestDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsResponseDto
import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionFailure
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

internal class TesterActionsMapper {
    fun toRequest(
        action: TesterAction,
        utcOffsetMinutes: Int,
    ): TesterActionsRequestDto = when (action) {
        TesterAction.ReadStatus -> createRequest(
            action = STATUS_ACTION,
            quota = null,
            utcOffsetMinutes = utcOffsetMinutes,
        )

        is TesterAction.Reset -> createRequest(
            action = RESET_ACTION,
            quota = action.quota.toWireName(),
            utcOffsetMinutes = utcOffsetMinutes,
        )

        TesterAction.ResetAll -> createRequest(
            action = RESET_ACTION,
            quota = ALL_QUOTAS,
            utcOffsetMinutes = utcOffsetMinutes,
        )

        is TesterAction.Exhaust -> createRequest(
            action = EXHAUST_ACTION,
            quota = action.quota.toWireName(),
            utcOffsetMinutes = utcOffsetMinutes,
        )
    }

    // Why: an allowance a newer server adds is one this build has no row for, so it is left out and the rest shows.
    fun toModels(response: TesterActionsResponseDto): List<TesterQuotaUsageModel> =
        response.quotas.mapNotNull { usage ->
            TesterQuota.entries.firstOrNull { quota -> quota.toWireName() == usage.quota }?.let { quota ->
                TesterQuotaUsageModel(
                    quota = quota,
                    used = usage.used,
                    limit = usage.limit,
                )
            }
        }

    fun toFailure(throwable: Throwable): TesterActionFailure = when {
        throwable is RestException ->
            if (throwable.readBodyField(CODE_FIELD) == NOT_A_TEST_ACCOUNT) {
                TesterActionFailure.NOT_A_TEST_ACCOUNT
            } else {
                TesterActionFailure.UNAVAILABLE
            }

        // Why: a request that runs out of time reached a server that answered too slowly, not a missing connection.
        throwable is HttpRequestTimeoutException -> TesterActionFailure.UNAVAILABLE

        throwable is HttpRequestException || throwable is IOException -> TesterActionFailure.NO_CONNECTION

        else -> TesterActionFailure.UNAVAILABLE
    }

    private fun createRequest(
        action: String,
        quota: String?,
        utcOffsetMinutes: Int,
    ): TesterActionsRequestDto = TesterActionsRequestDto(
        action = action,
        quota = quota,
        utcOffsetMinutes = utcOffsetMinutes,
    )

    private fun TesterQuota.toWireName(): String = name.lowercase()

    private companion object {
        const val STATUS_ACTION = "status"
        const val RESET_ACTION = "reset"
        const val EXHAUST_ACTION = "exhaust"
        const val ALL_QUOTAS = "all"
        const val CODE_FIELD = "code"
        const val NOT_A_TEST_ACCOUNT = "NOT_A_TEST_ACCOUNT"
    }
}
