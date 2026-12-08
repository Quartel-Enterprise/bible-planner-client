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

    // Why: the complete listener also runs for a canceled task, which would otherwise leave the request waiting.
    override suspend fun getToken(): String? = suspendCancellableCoroutine { continuation ->
        appCheck
            .getAppCheckToken(false)
            .addOnCompleteListener { task ->
                val token = if (task.isSuccessful) task.result?.token else null
                if (token == null) logger.w(task.exception) { "No App Check token" }
                continuation.resume(token)
            }
    }

    private companion object {
        const val LOG_TAG = "AppCheck"
    }
}
