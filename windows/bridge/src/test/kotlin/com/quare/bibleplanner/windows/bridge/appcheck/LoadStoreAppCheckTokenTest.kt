package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.hours

internal class LoadStoreAppCheckTokenTest {
    private val firstLoad = listOf("ticket", "ask ticket-1", "exchange key-1")
    private lateinit var calls: MutableList<String>
    private lateinit var refusedKeys: MutableSet<String>
    private lateinit var dataSource: FakeWindowsAppCheckDataSource
    private lateinit var loadToken: LoadStoreAppCheckToken

    @Test
    fun `GIVEN no key yet WHEN loading THEN exchanges the key the Store gives for the ticket`() = runTest {
        // Given
        prepareScenario()

        // When
        val token = loadToken()

        // Then
        assertEquals(createToken("key-1"), token)
        assertEquals(firstLoad, calls)
    }

    @Test
    fun `GIVEN a saved key WHEN loading again THEN exchanges the same key without asking the app`() = runTest {
        // Given
        prepareScenario()
        loadToken()

        // When
        val token = loadToken()

        // Then
        assertEquals(createToken("key-1"), token)
        assertEquals(firstLoad + "exchange key-1", calls)
    }

    @Test
    fun `GIVEN a saved key the Store no longer vouches for WHEN loading THEN asks for a new one once`() = runTest {
        // Given
        prepareScenario()
        loadToken()
        refusedKeys += "key-1"

        // When
        val token = loadToken()

        // Then
        assertEquals(createToken("key-2"), token)
        assertEquals(
            firstLoad + listOf("exchange key-1", "ticket", "ask ticket-2", "exchange key-2"),
            calls,
        )
    }

    @Test
    fun `GIVEN a key that replaced a refused one WHEN loading again THEN exchanges the new key`() = runTest {
        // Given
        prepareScenario()
        loadToken()
        refusedKeys += "key-1"
        loadToken()
        calls.clear()

        // When
        loadToken()

        // Then
        assertEquals(listOf("exchange key-2"), calls)
    }

    @Test
    fun `GIVEN a new key that is refused too WHEN loading THEN fails without asking a second time`() = runTest {
        // Given
        prepareScenario()
        loadToken()
        refusedKeys += setOf("key-1", "key-2")
        calls.clear()

        // When
        val result = runCatching { loadToken() }

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(listOf("exchange key-1", "ticket", "ask ticket-2", "exchange key-2"), calls)
    }

    @Test
    fun `GIVEN a first key that is refused WHEN loading THEN fails without asking a second time`() = runTest {
        // Given
        prepareScenario(refused = setOf("key-1"))

        // When
        val result = runCatching { loadToken() }

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(firstLoad, calls)
    }

    @Test
    fun `GIVEN a key refused right after being given WHEN loading again THEN starts from a new ticket`() = runTest {
        // Given
        prepareScenario(refused = setOf("key-1"))
        runCatching { loadToken() }
        calls.clear()

        // When
        val token = loadToken()

        // Then
        assertEquals(createToken("key-2"), token)
        assertEquals(listOf("ticket", "ask ticket-2", "exchange key-2"), calls)
    }

    @Test
    fun `GIVEN a Store that gives no key WHEN loading THEN fails without an exchange`() = runTest {
        // Given
        prepareScenario(hasStoreKey = false)

        // When
        val result = runCatching { loadToken() }

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(listOf("ticket", "ask ticket-1"), calls)
    }

    @Test
    fun `GIVEN a saved key and a server that fails WHEN loading THEN fails without asking the app`() = runTest {
        // Given
        prepareScenario()
        loadToken()
        calls.clear()
        dataSource.exchangeError = "Bad gateway"

        // When
        val result = runCatching { loadToken() }

        // Then
        assertEquals("Bad gateway", result.exceptionOrNull()?.message)
        assertEquals(listOf("exchange key-1"), calls)
    }

    @Test
    fun `GIVEN a server that failed on a new key WHEN it is back THEN exchanges that key`() = runTest {
        // Given
        prepareScenario()
        dataSource.exchangeError = "The server is down"
        runCatching { loadToken() }
        dataSource.exchangeError = null
        calls.clear()

        // When
        loadToken()

        // Then
        assertEquals(listOf("exchange key-1"), calls.toList())
    }

    @Test
    fun `GIVEN a server that failed with a saved key WHEN it is back THEN exchanges the same key`() = runTest {
        // Given
        prepareScenario()
        loadToken()
        dataSource.exchangeError = "Bad gateway"
        runCatching { loadToken() }
        dataSource.exchangeError = null
        calls.clear()

        // When
        val token = loadToken()

        // Then
        assertEquals(createToken("key-1"), token)
        assertEquals(listOf("exchange key-1"), calls)
    }

    @Test
    fun `GIVEN no ticket to be had WHEN loading THEN fails without asking the app`() = runTest {
        // Given
        prepareScenario()
        dataSource.ticketError = "Offline"

        // When
        val result = runCatching { loadToken() }

        // Then
        assertEquals("Offline", result.exceptionOrNull()?.message)
        assertEquals(listOf("ticket"), calls)
    }

    private fun createToken(key: String): AppCheckToken = AppCheckToken(
        token = "token of $key",
        lifetime = 1.hours,
    )

    private fun prepareScenario(
        refused: Set<String> = emptySet(),
        hasStoreKey: Boolean = true,
    ) {
        calls = mutableListOf()
        refusedKeys = refused.toMutableSet()
        dataSource = FakeWindowsAppCheckDataSource(
            calls = calls,
            exchange = { key -> createToken(key).takeIf { key !in refusedKeys } },
        )
        loadToken = LoadStoreAppCheckToken(
            dataSource = dataSource,
            requestStoreKey = { ticket ->
                calls += "ask $ticket"
                ticket.replace("ticket", "key").takeIf { hasStoreKey }
            },
        )
    }
}

private class FakeWindowsAppCheckDataSource(
    private val calls: MutableList<String>,
    private val exchange: (key: String) -> AppCheckToken?,
) : WindowsAppCheckDataSource {
    var ticketError: String? = null
    var exchangeError: String? = null
    private var ticketCount = 0

    override suspend fun fetchTicket(): String {
        calls += "ticket"
        ticketError?.let(::error)
        ticketCount++
        return "ticket-$ticketCount"
    }

    override suspend fun exchangeOrNull(storeKey: String): AppCheckToken? {
        calls += "exchange $storeKey"
        exchangeError?.let(::error)
        return exchange(storeKey)
    }
}
