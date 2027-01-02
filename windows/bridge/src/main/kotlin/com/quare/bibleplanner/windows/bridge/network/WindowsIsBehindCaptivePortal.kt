package com.quare.bibleplanner.windows.bridge.network

import com.quare.bibleplanner.core.connection.domain.usecase.IsBehindCaptivePortal
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: Java has no way to ask Windows, so it asks what Windows itself does: a plain address whose answer is a fixed
 * text, which a network that wants a sign-in replaces with its own page or a redirect to it. It must stay plain HTTP,
 * which such a network can answer, and no answer at all says nothing of a sign-in.
 */
internal class WindowsIsBehindCaptivePortal(
    private val timeSource: TimeSource,
    createClient: () -> HttpClient,
) : IsBehindCaptivePortal {
    // Why: every failed request asks, often several at once, and the network does not change between them.
    private val answerAge: Duration = 5.seconds
    private val mutex = Mutex()
    private var lastAnswer: Pair<TimeMark, Boolean>? = null
    private val timeout: Duration = 3.seconds
    private val redirects: IntRange = 300..399
    private val networkAuthenticationRequired: Int = 511
    private val client: HttpClient by lazy {
        createClient().config {
            // Why: the redirect is the sign of the portal.
            followRedirects = false
            expectSuccess = false
            install(HttpTimeout) { requestTimeoutMillis = timeout.inWholeMilliseconds }
        }
    }

    override suspend fun invoke(): Boolean = mutex.withLock {
        lastAnswer
            ?.takeIf { (mark, _) -> mark.elapsedNow() < answerAge }
            ?.second
            ?: fetchIsBehindPortal().also { isBehind -> lastAnswer = timeSource.markNow() to isBehind }
    }

    private suspend fun fetchIsBehindPortal(): Boolean = suspendRunCatching {
        val response = client.get(CHECK_URL)
        // Why: RFC 6585's 511 is the status a network that wants a sign-in is meant to answer with.
        response.status.isRedirect() ||
            response.status.value == networkAuthenticationRequired ||
            (response.status.isSuccess() && response.bodyAsText().trim() != EXPECTED_ANSWER)
    }.getOrDefault(false)

    private fun HttpStatusCode.isRedirect(): Boolean = value in redirects

    private companion object {
        const val CHECK_URL = "http://www.msftconnecttest.com/connecttest.txt"
        const val EXPECTED_ANSWER = "Microsoft Connect Test"
    }
}
