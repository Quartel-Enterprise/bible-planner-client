package com.quare.bibleplanner.core.episodes.data.mapper

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.provider.supabase.readBodyField
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import com.quare.bibleplanner.core.user.domain.exception.SessionRenewalException
import com.quare.bibleplanner.core.utils.isTemporaryHttpFailure
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.io.IOException

internal class EpisodeFailureMapper(
    private val findConnectionFailureCause: FindConnectionFailureCause,
) {
    private val logger = Logger.withTag(LOG_TAG)

    suspend fun toFailure(throwable: Throwable): EpisodeFailureModel {
        val failure = when (throwable) {
            is RestException -> toFailure(throwable)

            // Why: a session the server refused while being renewed needs a new sign-in.
            is NotSignedInException -> EpisodeFailureModel.LOGIN_REQUIRED

            is SessionRenewalException -> EpisodeFailureModel.SERVER_TROUBLE

            is EpisodeDownloadException -> when {
                throwable.statusCode == NOT_FOUND_STATUS -> EpisodeFailureModel.NOT_FOUND
                isTemporaryHttpFailure(throwable.statusCode) -> EpisodeFailureModel.SERVER_TROUBLE
                else -> EpisodeFailureModel.UNAVAILABLE
            }

            is HttpRequestException, is IOException -> findConnectionFailure(throwable)

            else -> EpisodeFailureModel.UNAVAILABLE
        }
        when (failure) {
            EpisodeFailureModel.UNAVAILABLE,
            EpisodeFailureModel.SERVER_TROUBLE,
            -> logger.e(throwable) { "Could not get the episode" }

            EpisodeFailureModel.APP_CHECK_REJECTED -> logger.e(throwable) { APP_CHECK_REJECTED_LOG }

            else -> Unit
        }
        return failure
    }

    private suspend fun findConnectionFailure(throwable: Throwable): EpisodeFailureModel =
        when (findConnectionFailureCause(throwable)) {
            ConnectionFailureCause.OFFLINE -> EpisodeFailureModel.NO_CONNECTION
            ConnectionFailureCause.UNCONFIRMED -> EpisodeFailureModel.NO_ANSWER
            ConnectionFailureCause.SLOW_NETWORK -> EpisodeFailureModel.SLOW_NETWORK
            ConnectionFailureCause.CAPTIVE_PORTAL -> EpisodeFailureModel.CAPTIVE_PORTAL
            ConnectionFailureCause.WRONG_CLOCK -> EpisodeFailureModel.WRONG_CLOCK
            ConnectionFailureCause.SERVER -> EpisodeFailureModel.SERVER_TROUBLE
            null -> EpisodeFailureModel.UNAVAILABLE
        }

    // Why: the function says why it refused in its "error" field; one it doesn't name may be the server's trouble.
    private suspend fun toFailure(exception: RestException): EpisodeFailureModel =
        when (exception.readBodyField(ERROR_FIELD)) {
            LOGIN_REQUIRED_CODE -> EpisodeFailureModel.LOGIN_REQUIRED
            PRO_REQUIRED_CODE -> EpisodeFailureModel.PRO_REQUIRED
            NOT_FOUND_CODE -> EpisodeFailureModel.NOT_FOUND
            APP_CHECK_FAILED_CODE -> EpisodeFailureModel.APP_CHECK_REJECTED
            else -> findConnectionFailure(exception)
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
