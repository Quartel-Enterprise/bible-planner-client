package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.connection.domain.ServerTroubleFailure
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.DiagnoseMissingAnswer
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.utils.isTemporaryHttpFailure
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.sse.SSEClientException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.io.IOException

internal class FindConnectionFailureCauseUseCase(
    private val diagnoseMissingAnswer: DiagnoseMissingAnswer,
    private val auth: Auth,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : FindConnectionFailureCause {
    override suspend fun invoke(throwable: Throwable): ConnectionFailureCause? {
        val statusCode = throwable.findStatusCodeOrNull()
        return when {
            throwable.isServerTroubleFailure() -> ConnectionFailureCause.SERVER
            statusCode != null -> ConnectionFailureCause.SERVER.takeIf { isServerTrouble(statusCode) }
            throwable.isMissingAnswer() -> diagnoseMissingAnswer()
            else -> null
        }
    }

    /*
     * Why: with the login service down, the edge functions refuse a good session with a 401. A token that hasn't
     * expired here is that case, while an expired or a missing one is a refusal the person can act on.
     */
    private fun isServerTrouble(statusCode: Int): Boolean =
        isTemporaryHttpFailure(statusCode) || (statusCode == HttpStatusCode.Unauthorized.value && hasLiveSession())

    private fun hasLiveSession(): Boolean {
        val expiresAt = auth.currentSessionOrNull()?.expiresAt ?: return false
        return expiresAt.toEpochMilliseconds() > currentTimestampProvider.getCurrentTimestamp()
    }

    private fun Throwable.isServerTroubleFailure(): Boolean = generateSequence(this) { it.cause }
        .take(MAX_CAUSES)
        .any { cause -> cause is ServerTroubleFailure }

    // Why: a caller may wrap the server's answer in an exception of its own.
    private fun Throwable.findStatusCodeOrNull(): Int? = generateSequence(this) { it.cause }
        .take(MAX_CAUSES)
        .firstNotNullOfOrNull { cause ->
            when (cause) {
                is RestException -> cause.statusCode
                is SSEClientException -> cause.response?.status?.value
                else -> null
            }
        }

    // Why: a stream that stalls is rethrown around its timeout, so the answer that never came is a cause further in.
    private fun Throwable.isMissingAnswer(): Boolean = generateSequence(this) { it.cause }
        .take(MAX_CAUSES)
        .any { cause ->
            cause is HttpRequestTimeoutException ||
                cause is HttpRequestException ||
                cause is TimeoutCancellationException ||
                cause is IOException
        }

    private companion object {
        const val MAX_CAUSES = 5
    }
}
