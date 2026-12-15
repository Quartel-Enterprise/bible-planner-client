package com.quare.bibleplanner.android.feature.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.SocialSignInResult
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.compose.auth.composable.GoogleDialogType
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithApple
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithGoogle
import io.github.jan.supabase.compose.auth.composeAuth
import org.koin.compose.koinInject

// Why: starts a provider's native sign-in from the states the login sheet's composition remembers.
internal fun interface NativeSignInLauncher {
    fun start(provider: LoginProvider)
}

/*
 * Why: the native Google and Apple sign-in states (compose-auth) live in the login sheet's composition, the only place
 * they start from; the sheet starts them on LoginUiAction.StartNativeSignIn and gets each outcome back as a
 * SocialAuthResult. iOS and macOS sign in with the ID token SwiftUI gets instead.
 */
@Composable
internal fun rememberNativeSignInLauncher(onResult: (LoginUiEvent) -> Unit): NativeSignInLauncher {
    val composeAuth = koinInject<SupabaseClient>().composeAuth
    val googleSignInState = composeAuth.rememberSignInWithGoogle(
        onResult = { result -> onResult(result.toAuthResultEvent(LoginProvider.GOOGLE)) },
        type = GoogleDialogType.BOTTOM_SHEET,
    )
    val appleSignInState = composeAuth.rememberSignInWithApple(
        onResult = { result -> onResult(result.toAuthResultEvent(LoginProvider.APPLE)) },
    )
    return remember(googleSignInState, appleSignInState) {
        NativeSignInLauncher { provider ->
            when (provider) {
                LoginProvider.GOOGLE -> googleSignInState.startFlow()
                LoginProvider.APPLE -> appleSignInState.startFlow()
            }
        }
    }
}

private fun NativeSignInResult.toAuthResultEvent(provider: LoginProvider): LoginUiEvent.SocialAuthResult =
    LoginUiEvent.SocialAuthResult(
        provider = provider,
        result = when (this) {
            is NativeSignInResult.Success -> SocialSignInResult.Success
            is NativeSignInResult.ClosedByUser -> SocialSignInResult.ClosedByUser
            is NativeSignInResult.NetworkError -> SocialSignInResult.NetworkError
            is NativeSignInResult.Error -> SocialSignInResult.Error(exception)
        },
    )
