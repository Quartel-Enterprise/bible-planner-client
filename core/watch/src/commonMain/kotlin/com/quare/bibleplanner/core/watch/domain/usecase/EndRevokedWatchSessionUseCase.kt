package com.quare.bibleplanner.core.watch.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.devices.domain.usecase.ObserveCurrentDeviceRevoked
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.core.user.domain.usecase.CheckRemoteSessionState
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.realtime.Realtime

/*
 * Why: a missing device row alone isn't proof (it can vanish while the session still works), so the server is asked
 * first, as on the phone. Signing out here is what KeepWatchAccount then reacts to.
 */
internal class EndRevokedWatchSessionUseCase(
    private val observeCurrentDeviceRevoked: ObserveCurrentDeviceRevoked,
    private val checkRemoteSessionState: CheckRemoteSessionState,
    private val auth: Auth,
    private val realtime: Realtime,
) : EndRevokedWatchSession {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun invoke() {
        observeCurrentDeviceRevoked().collect {
            if (checkRemoteSessionState() == RemoteSessionState.REVOKED) signOut()
        }
    }

    private suspend fun signOut() {
        /*
         * Why: a socket kept from the ended session would hold back the next connection, but failing to leave it isn't a
         * reason to keep the session.
         */
        suspendRunCatching {
            realtime.removeAllChannels()
            realtime.disconnect()
        }.onFailure { error -> logger.e(error) { "Could not leave realtime with the ended session" } }
        suspendRunCatching { auth.signOut() }
            .onFailure { error -> logger.e(error) { "Could not close the watch's ended session" } }
    }

    private companion object {
        const val LOG_TAG = "WatchSession"
    }
}
