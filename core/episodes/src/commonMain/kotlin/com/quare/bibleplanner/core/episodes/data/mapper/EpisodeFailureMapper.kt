package com.quare.bibleplanner.core.episodes.data.mapper

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal class EpisodeFailureMapper(
    private val json: Json,
) {
    private val logger = Logger.withTag(LOG_TAG)

    fun toFailure(throwable: Throwable): EpisodeFailureModel {
        val failure = when (throwable) {
            is RestException -> toFailure(throwable)

            is EpisodeDownloadException -> if (throwable.statusCode == NOT_FOUND_STATUS) {
                EpisodeFailureModel.NOT_FOUND
            } else {
                EpisodeFailureModel.UNAVAILABLE
            }

            // Why: a request that runs out of time reached a server that answered too slowly, not a missing connection.
            is HttpRequestTimeoutException -> EpisodeFailureModel.UNAVAILABLE

            is HttpRequestException -> EpisodeFailureModel.NO_CONNECTION

            is IOException -> EpisodeFailureModel.NO_CONNECTION

            else -> EpisodeFailureModel.UNAVAILABLE
        }
        if (failure == EpisodeFailureModel.UNAVAILABLE) {
            logger.e(throwable) { "Could not get the episode" }
        }
        return failure
    }

    // Why: the function says why it refused in its "error" field; a refusal it doesn't name is just unavailable.
    private fun toFailure(exception: RestException): EpisodeFailureModel = when (readErrorCode(exception.error)) {
        LOGIN_REQUIRED_CODE -> EpisodeFailureModel.LOGIN_REQUIRED
        PRO_REQUIRED_CODE -> EpisodeFailureModel.PRO_REQUIRED
        NOT_FOUND_CODE -> EpisodeFailureModel.NOT_FOUND
        else -> EpisodeFailureModel.UNAVAILABLE
    }

    private fun readErrorCode(body: String): String? = suspendRunCatching {
        json
            .parseToJsonElement(body)
            .jsonObject[ERROR_FIELD]
            ?.jsonPrimitive
            ?.contentOrNull
    }.getOrNull()

    private companion object {
        const val LOG_TAG = "Episodes"
        const val NOT_FOUND_STATUS = 404
        const val ERROR_FIELD = "error"
        const val LOGIN_REQUIRED_CODE = "login_required"
        const val PRO_REQUIRED_CODE = "pro_required"
        const val NOT_FOUND_CODE = "not_found"
    }
}
