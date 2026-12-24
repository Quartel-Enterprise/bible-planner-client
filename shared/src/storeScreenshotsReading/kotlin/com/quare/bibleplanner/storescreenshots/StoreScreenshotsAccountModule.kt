package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.supabase.testing.createFakeSupabaseClient
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.module.Module
import org.koin.dsl.module

private const val SUPABASE_URL = "https://store-screenshots.supabase.co"
private const val SUPABASE_KEY = "store-screenshots-anon-key"

/*
 * Why: a fake Supabase, signed out on every launch so a device signed in to a real account never syncs the seed, and the
 * seed's clock.
 */
internal fun createStoreScreenshotsAccountModule(
    clock: StoreScreenshotsClock,
    createServerEngine: () -> HttpClientEngine,
): Module = module {
    single<SessionManager> { MemorySessionManager() }
    single<SupabaseClient> {
        createFakeSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY,
            engine = createServerEngine(),
            sessionManager = get(),
        )
    }
    single<CurrentTimestampProvider> { clock }
}
