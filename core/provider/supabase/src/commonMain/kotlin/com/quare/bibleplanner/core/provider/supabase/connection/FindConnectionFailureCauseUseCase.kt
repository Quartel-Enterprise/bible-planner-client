package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.connection.domain.ServerTroubleFailure
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.DiagnoseMissingAnswer
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.utils.getCauses
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.sse.SSEClientException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.request
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.io.IOException

internal class FindConnectionFailureCauseUseCase(
    private val diagnoseMissingAnswer: DiagnoseMissingAnswer,
    private val auth: Auth,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : FindConnectionFailureCause {
    override suspend fun invoke(throwable: Throwable): ConnectionFailureCause? {
        val response = throwable.findResponseOrNull()
        return when {
            throwable.getCauses().any { cause -> cause is ServerTroubleFailure } -> ConnectionFailureCause.SERVER
            response != null -> ConnectionFailureCause.SERVER.takeIf { isCausedByServer(response) }
            throwable.isMissingAnswer() -> diagnoseMissingAnswer()
            else -> null
        }
    }

    /*
     * Why: with the login service down, the edge functions refuse a good session with a 401. A token that hasn't
     * expired here is that case, while an expired or a missing one is a refusal the person can act on.
     */
    private fun isCausedByServer(response: HttpResponse): Boolean = isServerTrouble(
        url = response.request.url,
        status = response.status.value,
    ) || (response.status == HttpStatusCode.Unauthorized && hasLiveSession())

    private fun hasLiveSession(): Boolean {
        val expiresAt = auth.currentSessionOrNull()?.expiresAt ?: return false
        return expiresAt.toEpochMilliseconds() > currentTimestampProvider.getCurrentTimestamp()
    }

    private fun Throwable.findResponseOrNull(): HttpResponse? = getCauses().firstNotNullOfOrNull { cause ->
        when (cause) {
            is RestException -> cause.response
            is SSEClientException -> cause.response
            else -> null
        }
    }

    // Why: a stream that stalls is rethrown around its timeout, so the answer that never came is a cause further in.
    private fun Throwable.isMissingAnswer(): Boolean = getCauses().any { cause ->
        cause is HttpRequestTimeoutException ||
            cause is HttpRequestException ||
            cause is TimeoutCancellationException ||
            cause is IOException
    }
}
