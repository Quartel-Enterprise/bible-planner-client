package com.quare.bibleplanner.windows.bridge.reporting

import com.sun.net.httpserver.HttpServer
import io.sentry.Sentry
import io.sentry.protocol.SentryId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.FileNotFoundException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.UnknownHostException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.GZIPInputStream
import javax.net.ssl.SSLHandshakeException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal class SentryCrashReporterTest {
    private val flushTimeout = 10.seconds
    private val envelopes = CopyOnWriteArrayList<String>()
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/") { exchange ->
            val isCompressed = exchange.requestHeaders.getFirst("Content-Encoding") == "gzip"
            val body = if (isCompressed) GZIPInputStream(exchange.requestBody) else exchange.requestBody
            envelopes += body.readBytes().decodeToString()
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        start()
    }
    private val localDsn = "http://public@127.0.0.1:${server.address.port}/1"
    private lateinit var crashReporter: SentryCrashReporter

    @AfterTest
    fun tearDown() {
        Sentry.close()
        server.stop(0)
    }

    @Test
    fun `GIVEN a DSN WHEN enabling collection THEN starts Sentry`() {
        // Given
        prepareScenario()

        // When
        crashReporter.setCollectionEnabled(true)

        // Then
        assertTrue(Sentry.isEnabled())
    }

    @Test
    fun `GIVEN no DSN WHEN enabling collection THEN keeps Sentry off`() {
        // Given
        prepareScenario(sentryDsn = "")

        // When
        crashReporter.setCollectionEnabled(true)

        // Then
        assertFalse(Sentry.isEnabled())
    }

    @Test
    fun `GIVEN Sentry running WHEN disabling collection THEN stops Sentry`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)

        // When
        crashReporter.setCollectionEnabled(false)

        // Then
        assertFalse(Sentry.isEnabled())
    }

    @Test
    fun `GIVEN collection turned off WHEN recording an exception THEN nothing is captured`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)
        crashReporter.setCollectionEnabled(false)

        // When
        crashReporter.recordException(IllegalStateException("boom"))

        // Then
        assertEquals(SentryId.EMPTY_ID, Sentry.getLastEventId())
        assertEquals(emptyList(), envelopes.toList())
    }

    @Test
    fun `GIVEN collection on WHEN recording an exception THEN reports it with the release and no server name`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)

        // When
        crashReporter.recordException(IllegalStateException("boom"))

        // Then
        val event = getReportedEvent()
        assertEquals("com.quare.bibleplanner@9.9.9", event["release"]?.jsonPrimitive?.content)
        assertNull(event["server_name"])
        assertEquals(listOf("boom"), event.getExceptionMessages())
    }

    @Test
    fun `GIVEN an exception and a cause that name the home folder WHEN recording it THEN the folder never leaves`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)
        val cause = IllegalStateException("""No access to C:\Users\someone\file.db""")

        // When
        crashReporter.recordException(IllegalStateException("Can't read c:/users/someone/file.db", cause))

        // Then
        assertEquals(
            setOf("""No access to ~\file.db""", "Can't read ~/file.db"),
            getReportedEvent().getExceptionMessages().toSet(),
        )
        assertFalse(envelopes.any { envelope -> envelope.contains("someone", ignoreCase = true) })
    }

    @Test
    fun `GIVEN collection on WHEN recording a request that failed offline THEN reports nothing`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)
        val cause = UnknownHostException("api.revenuecat.com")

        // When
        crashReporter.recordException(IllegalStateException("No subscriber", cause))

        // Then
        Sentry.flush(flushTimeout.inWholeMilliseconds)
        assertFalse(envelopes.any { envelope -> envelope.contains("revenuecat") })
    }

    @Test
    fun `GIVEN collection on WHEN no certificate is trusted THEN reports it once`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)

        // When
        repeat(3) { crashReporter.recordException(SSLHandshakeException("PKIX path building failed")) }

        // Then
        assertEquals(listOf("PKIX path building failed"), getReportedEvent().getExceptionMessages())
    }

    @Test
    fun `GIVEN collection on WHEN a network failure ends the bridge THEN reports it`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)

        // When
        crashReporter.recordException(BridgeStoppedException(UnknownHostException("host")))

        // Then
        assertContains(getReportedEvent().getExceptionMessages(), "The bridge stopped")
    }

    @Test
    fun `GIVEN collection on WHEN recording a file that was not read THEN reports it`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)

        // When
        crashReporter.recordException(FileNotFoundException("verses.json"))

        // Then
        assertEquals(listOf("verses.json"), getReportedEvent().getExceptionMessages())
    }

    @Test
    fun `GIVEN an exception without a message WHEN recording it THEN it is still reported`() {
        // Given
        prepareScenario()
        crashReporter.setCollectionEnabled(true)

        // When
        crashReporter.recordException(IllegalStateException())

        // Then
        assertContains(getReportedEvent().toString(), "IllegalStateException")
    }

    // Why: an envelope is lines of JSON, and the event is the one with the exception.
    private fun getReportedEvent(): JsonObject {
        Sentry.flush(flushTimeout.inWholeMilliseconds)
        return envelopes
            .flatMap(String::lines)
            .filter(String::isNotBlank)
            .map { line -> Json.parseToJsonElement(line).jsonObject }
            .single { json -> "exception" in json }
    }

    private fun JsonObject.getExceptionMessages(): List<String> = getValue("exception")
        .jsonObject
        .getValue("values")
        .jsonArray
        .mapNotNull { exception -> exception.jsonObject["value"]?.jsonPrimitive?.content }

    private fun prepareScenario(sentryDsn: String = localDsn) {
        crashReporter = SentryCrashReporter(
            config = ReportingConfig(
                measurementId = "",
                apiSecret = "",
                sentryDsn = sentryDsn,
                appVersion = "9.9.9",
            ),
            hideHomeFolder = HideHomeFolder("""C:\Users\someone"""),
        )
    }
}
