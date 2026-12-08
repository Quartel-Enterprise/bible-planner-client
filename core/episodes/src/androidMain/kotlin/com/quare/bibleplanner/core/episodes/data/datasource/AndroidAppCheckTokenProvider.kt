package com.quare.bibleplanner.core.episodes.data.datasource

import co.touchlab.kermit.Logger
import com.google.firebase.appcheck.FirebaseAppCheck
import com.quare.bibleplanner.core.episodes.domain.service.AppCheckTokenProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

// Why: a token App Check can't give (no Play services, an unrecognized app) is left out, so the function refuses it.
internal class AndroidAppCheckTokenProvider(
    private val appCheck: FirebaseAppCheck,
) : AppCheckTokenProvider {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun getToken(): String? = suspendCancellableCoroutine { continuation ->
        appCheck
            .getAppCheckToken(false)
            .addOnSuccessListener { result -> continuation.resume(result.token) }
            .addOnFailureListener { exception ->
                logger.w(exception) { "No App Check token" }
                continuation.resume(null)
            }
    }

    private companion object {
        const val LOG_TAG = "AppCheck"
    }
}
