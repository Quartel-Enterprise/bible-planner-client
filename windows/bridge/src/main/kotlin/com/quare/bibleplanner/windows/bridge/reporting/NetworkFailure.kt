package com.quare.bibleplanner.windows.bridge.reporting

import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.ClosedChannelException
import java.nio.channels.UnresolvedAddressException
import javax.net.ssl.SSLException

// Why: a cause may lead back to its own start.
private const val MAX_CAUSES = 10
private val networkFailures = listOf(
    ClosedChannelException::class,
    ConnectTimeoutException::class,
    HttpRequestException::class,
    HttpRequestTimeoutException::class,
    SSLException::class,
    SocketException::class,
    SocketTimeoutException::class,
    UnknownHostException::class,
    UnresolvedAddressException::class,
)

// Why: not every IOException, since one of a file is worth a report.
internal fun Throwable.isNetworkFailure(): Boolean = generateSequence(this) { throwable -> throwable.cause }
    .take(MAX_CAUSES)
    .any { throwable -> networkFailures.any { failure -> failure.isInstance(throwable) } }
