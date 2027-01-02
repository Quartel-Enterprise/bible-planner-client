package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.connection.domain.usecase.CheckConnection
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import com.quare.bibleplanner.core.provider.supabase.connection.CheckConnectionUseCase
import com.quare.bibleplanner.core.provider.supabase.connection.FindConnectionFailureCauseUseCase
import com.quare.bibleplanner.core.provider.supabase.functions.EdgeFunctionHeaders
import com.quare.bibleplanner.core.provider.supabase.functions.getCurrentAppPlatform
import com.quare.bibleplanner.core.provider.supabase.generated.SupabaseBuildKonfig
import com.quare.bibleplanner.core.provider.supabase.session.DataStoreSessionAuditStore
import com.quare.bibleplanner.core.provider.supabase.session.ExpectedSessionDeletion
import com.quare.bibleplanner.core.provider.supabase.session.MonitoredSessionManager
import com.quare.bibleplanner.core.provider.supabase.session.SessionAuditStore
import com.quare.bibleplanner.core.provider.supabase.session.createPlatformSessionManager
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.BucketApi
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import org.koin.core.qualifier.named
import org.koin.dsl.module

const val CONTENT_BUCKET = "content"
const val AVATARS_BUCKET = "avatars"
const val NOTE_DRAWINGS_BUCKET = "note-drawings"

val supabaseModule = module {
    single<SessionAuditStore> {
        DataStoreSessionAuditStore(
            dataStore = get(),
            currentTimestampProvider = get(),
        )
    }
    single { ExpectedSessionDeletion() }
    single<SessionManager> {
        MonitoredSessionManager(
            delegate = createPlatformSessionManager(),
            auditStore = get(),
            expectedSessionDeletion = get(),
        )
    }
    single<SupabaseClient> {
        getSupabaseClient(
            supabaseUrl = SupabaseBuildKonfig.SUPABASE_URL,
            supabaseKey = SupabaseBuildKonfig.SUPABASE_API_KEY,
            googleWebClientId = SupabaseBuildKonfig.SUPABASE_GOOGLE_WEB_CLIENT_ID,
            monitoredSessionManager = get(),
            edgeFunctionHeaders = EdgeFunctionHeaders(
                appVersion = SupabaseBuildKonfig.APP_VERSION,
                appPlatform = getCurrentAppPlatform(),
                appCheckTokenProvider = get(),
                applicationScope = get(),
            ),
            connectionOutcomeRecorder = get(),
            engine = createPlatformHttpEngine(),
        )
    }
    factory<CheckConnection> { CheckConnectionUseCase(supabaseClient = get()) }
    factory<FindConnectionFailureCause> {
        FindConnectionFailureCauseUseCase(
            diagnoseMissingAnswer = get(),
            auth = get(),
            currentTimestampProvider = get(),
        )
    }
    single<Auth> { get<SupabaseClient>().auth }
    single<StateFlow<SessionStatus>> { get<Auth>().sessionStatus.filterTransientInitializing() }
    single<Realtime> { SerializedRemovalRealtime(delegate = get<SupabaseClient>().realtime) }
    single<Functions> { get<SupabaseClient>().functions }
    single<BucketApi>(named(CONTENT_BUCKET)) {
        get<SupabaseClient>().storage.from(CONTENT_BUCKET)
    }
    single<BucketApi>(named(AVATARS_BUCKET)) {
        get<SupabaseClient>().storage.from(AVATARS_BUCKET)
    }
    single<BucketApi>(named(NOTE_DRAWINGS_BUCKET)) {
        get<SupabaseClient>().storage.from(NOTE_DRAWINGS_BUCKET)
    }
}

private fun StateFlow<SessionStatus>.filterTransientInitializing(): StateFlow<SessionStatus> =
    runningReduce { resolved, next ->
        if (next is SessionStatus.Initializing) resolved else next
    }.stateIn(
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        started = SharingStarted.Eagerly,
        initialValue = value,
    )
