package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiState
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiAction
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionMapperTest {
    private val mapper = ConnectionMapper()
    private val sharedCauses = listOf(
        ConnectionFailureCause.SERVER,
        ConnectionFailureCause.OFFLINE,
        ConnectionFailureCause.UNCONFIRMED,
        ConnectionFailureCause.SLOW_NETWORK,
        ConnectionFailureCause.CAPTIVE_PORTAL,
        ConnectionFailureCause.WRONG_CLOCK,
    )
    private val stateCauses = listOf(
        ConnectionCause.Server,
        ConnectionCause.Offline,
        ConnectionCause.Unconfirmed,
        ConnectionCause.SlowNetwork,
        ConnectionCause.CaptivePortal,
        ConnectionCause.WrongClock,
    )

    @Test
    fun `GIVEN an outage of each cause and none WHEN mapping the notice THEN each names its cause`() {
        // Given
        val states = (sharedCauses + null).map { cause ->
            ConnectionNoticeUiState(
                cause = cause,
                isSessionLost = false,
            )
        }

        // When
        val notices = states.map(mapper::mapState)

        // Then
        assertEquals(
            (stateCauses + null).map { cause ->
                ConnectionState(
                    cause = cause,
                    isSessionLost = false,
                )
            },
            notices,
        )
    }

    @Test
    fun `GIVEN a lost session WHEN mapping the notice THEN says the session is lost`() {
        // Given
        val state = ConnectionNoticeUiState(
            cause = null,
            isSessionLost = true,
        )

        // When
        val notice = mapper.mapState(state)

        // Then
        assertEquals(
            ConnectionState(
                cause = null,
                isSessionLost = true,
            ),
            notice,
        )
    }

    @Test
    fun `GIVEN a trouble of each cause WHEN mapping its page THEN each names its cause`() {
        // Given
        val states = sharedCauses.map { cause -> troubleState(cause = cause) }

        // When
        val causes = states.map { state -> mapper.mapTrouble(state).cause }

        // Then
        assertEquals<List<ConnectionCause?>>(stateCauses, causes)
    }

    @Test
    fun `GIVEN a trouble being retried WHEN mapping its page THEN keeps each value`() {
        // Given
        val state = troubleState(
            cause = ConnectionFailureCause.SERVER,
            isSignedIn = true,
            lastAttemptAtMillis = 42L,
            isRetrying = true,
        )

        // When
        val page = mapper.mapTrouble(state)

        // Then
        assertEquals(
            ConnectionTroubleState(
                cause = ConnectionCause.Server,
                isSignedIn = true,
                lastAttemptAtMillis = 42L,
                isRetrying = true,
            ),
            page,
        )
    }

    @Test
    fun `GIVEN a trouble that ended while the page was open WHEN mapping it THEN there is no cause`() {
        // Given
        val state = troubleState(cause = null)

        // When
        val page = mapper.mapTrouble(state)

        // Then
        assertEquals(
            ConnectionTroubleState(
                cause = null,
                isSignedIn = false,
                lastAttemptAtMillis = null,
                isRetrying = false,
            ),
            page,
        )
    }

    @Test
    fun `GIVEN every event of the page WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val events = listOf(
            ConnectionTroubleEvent.Retry,
            ConnectionTroubleEvent.Fix,
            ConnectionTroubleEvent.ReturnedFromFix,
            ConnectionTroubleEvent.Dismiss,
        )

        // When
        val mapped = events.map(mapper::mapTroubleEvent)

        // Then
        assertEquals(
            listOf(
                ConnectionTroubleUiEvent.OnRetryClick,
                ConnectionTroubleUiEvent.OnFixClick,
                ConnectionTroubleUiEvent.OnReturnFromFix,
                ConnectionTroubleUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a fix of each cause WHEN mapping the action THEN each asks to open its own`() {
        // Given
        val actions = sharedCauses.map(ConnectionTroubleUiAction::OpenFix)

        // When
        val mapped = actions.map(mapper::mapTroubleAction)

        // Then
        assertEquals(stateCauses.map(ConnectionTroubleAction::OpenFix), mapped)
    }

    private fun troubleState(
        cause: ConnectionFailureCause?,
        isSignedIn: Boolean = false,
        lastAttemptAtMillis: Long? = null,
        isRetrying: Boolean = false,
    ): ConnectionTroubleUiState = ConnectionTroubleUiState(
        cause = cause,
        isSignedIn = isSignedIn,
        lastAttemptAtMillis = lastAttemptAtMillis,
        isRetrying = isRetrying,
    )
}
