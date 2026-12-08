package com.quare.bibleplanner.core.episodes.data.mapper

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.provider.supabase.readBodyField
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import com.quare.bibleplanner.core.user.domain.exception.SessionRenewalException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

internal class EpisodeFailureMapper {
    private val logger = Logger.withTag(LOG_TAG)

    fun toFailure(throwable: Throwable): EpisodeFailureModel {
        val failure = when (throwable) {
            is RestException -> toFailure(throwable)

            // Why: a session the server refused while being renewed needs a new sign-in.
            is NotSignedInException -> EpisodeFailureModel.LOGIN_REQUIRED

            is SessionRenewalException -> EpisodeFailureModel.UNAVAILABLE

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
    private fun toFailure(exception: RestException): EpisodeFailureModel = when (exception.readBodyField(ERROR_FIELD)) {
        LOGIN_REQUIRED_CODE -> EpisodeFailureModel.LOGIN_REQUIRED
        PRO_REQUIRED_CODE -> EpisodeFailureModel.PRO_REQUIRED
        NOT_FOUND_CODE -> EpisodeFailureModel.NOT_FOUND
        else -> EpisodeFailureModel.UNAVAILABLE
    }

    private companion object {
        const val LOG_TAG = "Episodes"
        const val NOT_FOUND_STATUS = 404
        const val ERROR_FIELD = "error"
        const val LOGIN_REQUIRED_CODE = "login_required"
        const val PRO_REQUIRED_CODE = "pro_required"
        const val NOT_FOUND_CODE = "not_found"
    }
}
