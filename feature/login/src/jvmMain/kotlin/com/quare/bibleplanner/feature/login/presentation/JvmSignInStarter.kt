package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.callback.SignInCallback
import com.quare.bibleplanner.feature.login.presentation.callback.SignInCallbackServer
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Apple
import io.github.jan.supabase.auth.providers.Google
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

internal class JvmSignInStarter(
    private val supabaseClient: SupabaseClient,
    private val getDesktopAuthSuccessHtmlFlow: GetDesktopAuthSuccessHtmlFlow,
) : SignInStarter {
    // Why: a password, a second factor and an account to recover take minutes.
    private val callbackTimeout: Duration = 10.minutes

    override suspend fun invoke(provider: LoginProvider): Result<SignInStart> = suspendRunCatching {
        SignInCallbackServer().use { server ->
            openPage(
                provider = provider,
                redirectUrl = server.address,
            )
            val callback = withTimeoutOrNull(callbackTimeout) { server.awaitCallback() }
                ?: throw SignInTimeoutException()
            // Why: the session closes the login, which cancels this, and the browser still waits for its page.
            withContext(NonCancellable) { getSignInOutcome(callback) }
        }
    }

    private suspend fun getSignInOutcome(callback: SignInCallback): SignInStart {
        val result = when (val answer = callback.answer) {
            is SignInCallback.Answer.Code -> suspendRunCatching {
                supabaseClient.auth.exchangeCodeForSession(answer.value)
                SignInStart.STARTED
            }

            SignInCallback.Answer.Canceled -> Result.success(SignInStart.CANCELED)

            is SignInCallback.Answer.Refused -> Result.failure(SignInRefusedException(answer.message))
        }
        val isSignedIn = result.getOrNull() == SignInStart.STARTED
        // Why: the page is only a courtesy, so a browser that is gone doesn't undo the sign-in.
        suspendRunCatching {
            callback.respond(getDesktopAuthSuccessHtmlFlow(isSignedIn).first().getOrElse { PLAIN_PAGE })
        }
        return result.getOrThrow()
    }

    @OptIn(SupabaseExperimental::class)
    private suspend fun openPage(
        provider: LoginProvider,
        redirectUrl: String,
    ) {
        val auth = supabaseClient.auth
        val url = when (provider) {
            LoginProvider.GOOGLE -> auth.getOAuthUrl(
                provider = Google,
                redirectUrl = redirectUrl,
            ) {
                scopes.add("email")
                scopes.add("profile")
            }

            LoginProvider.APPLE -> auth.getOAuthUrl(
                provider = Apple,
                redirectUrl = redirectUrl,
            )
        }
        auth.config.urlLauncher.openUrl(
            supabase = supabaseClient,
            url = url,
        )
    }

    private companion object {
        const val PLAIN_PAGE = "<!DOCTYPE html><title>Bible Planner</title><p>Bible Planner</p>"
    }
}
