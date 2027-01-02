package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import com.quare.bibleplanner.core.network.data.utils.FetchFailurePlugin
import com.quare.bibleplanner.core.provider.supabase.connection.createConnectionOutcomePlugin
import com.quare.bibleplanner.core.provider.supabase.functions.EdgeFunctionHeaders
import com.quare.bibleplanner.core.provider.supabase.functions.createEdgeFunctionHeadersPlugin
import com.quare.bibleplanner.core.provider.supabase.session.TemporaryRefreshFailurePlugin
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.HttpClientEngine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val realtimeHeartbeatInterval: Duration = 10.seconds
private val realtimeReconnectDelay: Duration = 3.seconds
private val supabaseRequestTimeout: Duration = 30.seconds

// Why: httpConfig is the one hook on the Ktor client every function call goes through, the SSE streams included.
@OptIn(SupabaseInternal::class)
internal fun getSupabaseClient(
    supabaseUrl: String,
    supabaseKey: String,
    googleWebClientId: String,
    monitoredSessionManager: SessionManager,
    edgeFunctionHeaders: EdgeFunctionHeaders,
    connectionOutcomeRecorder: ConnectionOutcomeRecorder,
    engine: HttpClientEngine,
): SupabaseClient = createSupabaseClient(
    supabaseUrl = supabaseUrl,
    supabaseKey = supabaseKey,
) {
    httpEngine = engine
    requestTimeout = supabaseRequestTimeout
    defaultLoggingFactory = ::KermitSupabaseLoggingProcessor
    httpConfig {
        /*
         * Why: the first one wraps the others. It turns a renewal's server error into a failed request, so the observer
         * goes inside it and still sees the server's answer.
         */
        install(TemporaryRefreshFailurePlugin)
        // Why: outside the next one, so it sees the web's failed fetch as the IOException that one turns it into.
        install(createConnectionOutcomePlugin(connectionOutcomeRecorder))
        install(FetchFailurePlugin)
        install(createEdgeFunctionHeadersPlugin(edgeFunctionHeaders))
    }
    install(Auth) {
        platformConfig()
        sessionManager = monitoredSessionManager
    }
    installNativeSignIn(googleWebClientId)
    install(Storage)
    install(Postgrest)
    install(Functions)
    install(Realtime) {
        heartbeatInterval = realtimeHeartbeatInterval
        reconnectDelay = realtimeReconnectDelay
    }
}
