package com.quare.bibleplanner.core.provider.supabase.functions

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.appcheck.APP_CHECK_HEADER
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HeadersBuilder
import io.ktor.http.encodedPath
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: the functions enforce App Check per app version and platform, so every call says which app it comes from.
internal class EdgeFunctionHeaders(
    private val appVersion: String,
    private val appPlatform: AppPlatform,
    private val appCheckTokenProvider: AppCheckTokenProvider,
    private val applicationScope: ApplicationScope,
) {
    // Why: the SDK hands back its cached token at once; a stuck attestation must not hold the call back.
    private val appCheckTimeout: Duration = 3.seconds
    private val logger = Logger.withTag(LOG_TAG)

    suspend fun applyTo(request: HttpRequestBuilder) {
        if (!request.url.encodedPath.contains(FUNCTIONS_PATH)) return
        val headers = request.headers
        headers.appendIfAbsent(
            name = APP_VERSION_HEADER,
            value = appVersion,
        )
        headers.appendIfAbsent(
            name = APP_PLATFORM_HEADER,
            value = appPlatform.headerValue,
        )
        // Why: a caller that already fetched its own token (the episode function, with a longer wait) keeps it.
        if (headers.contains(APP_CHECK_HEADER) || request.attributes.contains(AppCheckFetchedByCaller)) return
        getAppCheckTokenOrNull()?.let { token -> headers.append(APP_CHECK_HEADER, token) }
    }

    // Why: a call never fails over App Check; without a token it goes on and the function decides.
    private suspend fun getAppCheckTokenOrNull(): String? = suspendRunCatching {
        /*
         * Why: fetched outside the call, so the wait ends on time even where the provider can't be canceled (the Swift
         * one on iOS and macOS), and a late token still lands in the SDK's cache for the next call. Boxed, so a
         * provider that answers null is told apart from one that ran out of time.
         */
        val fetch = applicationScope.async { appCheckTokenProvider.getToken() }
        val fetched = withTimeoutOrNull(appCheckTimeout) { Result.success(fetch.await()) }
        if (fetched == null) logger.w { "No App Check token within $appCheckTimeout" }
        fetched?.getOrNull()
    }.onFailure { failure ->
        logger.w(failure) { "No App Check token" }
    }.getOrNull()

    private fun HeadersBuilder.appendIfAbsent(
        name: String,
        value: String,
    ) {
        if (!contains(name)) append(name, value)
    }

    private companion object {
        const val LOG_TAG = "AppCheck"
        const val FUNCTIONS_PATH = "/functions/v1/"
        const val APP_VERSION_HEADER = "x-app-version"
        const val APP_PLATFORM_HEADER = "x-app-platform"
    }
}
