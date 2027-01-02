package com.quare.bibleplanner.feature.login.presentation.mapper

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.DiagnoseMissingAnswer
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import com.quare.bibleplanner.feature.login.presentation.model.LoginError

internal class ThrowableToLoginErrorMapper(
    private val findConnectionFailureCause: FindConnectionFailureCause,
    private val diagnoseMissingAnswer: DiagnoseMissingAnswer,
) {
    // Why: the sign-in libraries only say the request got no answer, with no exception to read the cause from.
    suspend fun findMissingAnswerError(): LoginError = diagnoseMissingAnswer().toLoginError()

    // Why: Supabase answers a sign-in without an email with a 500, so that refusal is told before the server's trouble.
    suspend operator fun invoke(throwable: Throwable?): LoginError = when {
        throwable == null -> LoginError.GENERIC
        throwable.isMissingProviderEmail() -> LoginError.EMAIL_REQUIRED
        else -> findConnectionFailureCause(throwable).toLoginError()
    }

    private fun ConnectionFailureCause?.toLoginError(): LoginError = when (this) {
        null -> LoginError.GENERIC
        ConnectionFailureCause.SERVER -> LoginError.SERVER
        ConnectionFailureCause.OFFLINE -> LoginError.CONNECTION
        ConnectionFailureCause.UNCONFIRMED -> LoginError.UNCONFIRMED
        ConnectionFailureCause.SLOW_NETWORK -> LoginError.SLOW_NETWORK
        ConnectionFailureCause.CAPTIVE_PORTAL -> LoginError.CAPTIVE_PORTAL
        ConnectionFailureCause.WRONG_CLOCK -> LoginError.WRONG_CLOCK
    }

    /*
     * Why: Supabase rejects sign-ins without a provider email (e.g. Apple with the email scope
     * withheld) while "Allow users without an email" is off; matched by message since GoTrue
     * exposes no error code yet (supabase/auth#2584).
     */
    private fun Throwable?.isMissingProviderEmail(): Boolean =
        this?.message?.contains(MISSING_PROVIDER_EMAIL_MESSAGE, ignoreCase = true) == true

    private companion object {
        const val MISSING_PROVIDER_EMAIL_MESSAGE = "Error getting user email from external provider"
    }
}
