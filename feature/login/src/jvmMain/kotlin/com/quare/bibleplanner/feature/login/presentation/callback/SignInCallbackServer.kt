package com.quare.bibleplanner.feature.login.presentation.callback

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URLDecoder

/*
 * Why: supabase-kt's own server listens on every network interface, which makes the firewall ask about the app and lets the
 * local network answer the sign-in, and it goes away after a minute without a word. This one is only on this computer.
 */
internal class SignInCallbackServer : AutoCloseable {
    private val callback = CompletableDeferred<SignInCallback>()
    private val server = startServer(InetSocketAddress(IPV4_LOOPBACK, 0))

    // Why: the browser may try localhost's IPv6 address first. A computer without one only has the other.
    private val ipv6Server = runCatching {
        startServer(InetSocketAddress(IPV6_LOOPBACK, server.address.port))
    }.getOrNull()

    // Why: a name, since the addresses Supabase may come back to are listed as http://localhost:**.
    val address: String = "http://localhost:${server.address.port}"

    suspend fun awaitCallback(): SignInCallback = callback.await()

    override fun close() {
        server.stop(0)
        ipv6Server?.stop(0)
    }

    private fun startServer(address: InetSocketAddress): HttpServer = HttpServer.create(address, 0).apply {
        createContext("/", ::handle)
        start()
    }

    private fun handle(exchange: HttpExchange) {
        val answer = findAnswerOrNull(exchange.requestURI.rawQuery.orEmpty())
        val isTaken = exchange.requestMethod == "GET" &&
            exchange.requestURI.path == "/" &&
            answer != null &&
            callback.complete(
                SignInCallback(
                    answer = answer,
                    respond = { html -> respond(exchange, html) },
                ),
            )
        // Why: the browser also asks for an icon, and may load the page again.
        if (!isTaken) {
            exchange.sendResponseHeaders(HttpURLConnection.HTTP_NOT_FOUND, NO_BODY)
            exchange.close()
        }
    }

    private suspend fun respond(
        exchange: HttpExchange,
        html: String,
    ) {
        withContext(Dispatchers.IO) { send(exchange, html) }
    }

    private fun send(
        exchange: HttpExchange,
        html: String,
    ) {
        exchange.use {
            val body = html.encodeToByteArray()
            exchange.responseHeaders["Content-Type"] = "text/html; charset=utf-8"
            exchange.responseHeaders["Cache-Control"] = "no-store"
            exchange.responseHeaders["Connection"] = "close"
            exchange.sendResponseHeaders(HttpURLConnection.HTTP_OK, body.size.toLong())
            exchange.responseBody.write(body)
        }
    }

    private fun findAnswerOrNull(query: String): SignInCallback.Answer? {
        val parameters = query
            .split("&")
            .filter { parameter -> "=" in parameter }
            .associate { parameter -> decode(parameter.substringBefore("=")) to decode(parameter.substringAfter("=")) }
        val code = parameters["code"]
        val error = parameters["error"]
        // Why: Supabase's own refusals, as of a banned account, are access_denied too, but come with a code of theirs.
        val isCanceled = error == APPLE_CANCELED || (error == ACCESS_DENIED && "error_code" !in parameters)
        return when {
            isCanceled -> SignInCallback.Answer.Canceled
            error != null -> SignInCallback.Answer.Refused(parameters["error_description"] ?: error)
            !code.isNullOrBlank() -> SignInCallback.Answer.Code(code)
            else -> null
        }
    }

    // Why: a page of somebody else may send anything, and a bad escape is no answer.
    private fun decode(text: String): String = runCatching {
        URLDecoder.decode(text, Charsets.UTF_8)
    }.getOrDefault("")

    private fun HttpExchange.use(block: () -> Unit) {
        try {
            block()
        } finally {
            close()
        }
    }

    private companion object {
        const val IPV4_LOOPBACK = "127.0.0.1"
        const val IPV6_LOOPBACK = "::1"
        const val NO_BODY = -1L
        const val ACCESS_DENIED = "access_denied"
        const val APPLE_CANCELED = "user_cancelled_authorize"
    }
}
