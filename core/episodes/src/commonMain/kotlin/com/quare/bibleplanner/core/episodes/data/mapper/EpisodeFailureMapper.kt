package com.quare.bibleplanner.core.episodes.data.mapper

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.provider.supabase.readBodyField
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import com.quare.bibleplanner.core.user.domain.exception.SessionRenewalException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.io.IOException
import software.quare.connectivity.IsConnected

internal class EpisodeFailureMapper(
    private val isConnected: IsConnected,
) {
    private val logger = Logger.withTag(LOG_TAG)

    suspend fun toFailure(throwable: Throwable): EpisodeFailureModel {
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

            is HttpRequestException -> findLostConnectionFailure()

            is IOException -> findLostConnectionFailure()

            else -> EpisodeFailureModel.UNAVAILABLE
        }
        when (failure) {
            EpisodeFailureModel.UNAVAILABLE -> logger.e(throwable) { "Could not get the episode" }
            EpisodeFailureModel.APP_CHECK_REJECTED -> logger.e(throwable) { APP_CHECK_REJECTED_LOG }
            else -> Unit
        }
        return failure
    }

    private suspend fun findLostConnectionFailure(): EpisodeFailureModel =
        if (isConnected()) EpisodeFailureModel.NO_ANSWER else EpisodeFailureModel.NO_CONNECTION

    // Why: the function says why it refused in its "error" field; a refusal it doesn't name is just unavailable.
    private fun toFailure(exception: RestException): EpisodeFailureModel = when (exception.readBodyField(ERROR_FIELD)) {
        LOGIN_REQUIRED_CODE -> EpisodeFailureModel.LOGIN_REQUIRED
        PRO_REQUIRED_CODE -> EpisodeFailureModel.PRO_REQUIRED
        NOT_FOUND_CODE -> EpisodeFailureModel.NOT_FOUND
        APP_CHECK_FAILED_CODE -> EpisodeFailureModel.APP_CHECK_REJECTED
        else -> EpisodeFailureModel.UNAVAILABLE
    }

    private companion object {
        const val LOG_TAG = "Episodes"
        const val NOT_FOUND_STATUS = 404
        const val ERROR_FIELD = "error"
        const val LOGIN_REQUIRED_CODE = "login_required"
        const val PRO_REQUIRED_CODE = "pro_required"
        const val NOT_FOUND_CODE = "not_found"
        const val APP_CHECK_FAILED_CODE = "app_check_failed"

        // Why: in a debug build this is almost always a debug token Firebase doesn't know yet, so it names the fix.
        const val APP_CHECK_REJECTED_LOG = "App Check refused the episode request. In a debug build, run " +
            "scripts/setup-local-app-check.sh to register the local debug token, then rebuild"
    }
}
