package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClientBuilder

/*
 * Why: only Android signs in with compose-auth's native Google and Apple sheets, so each platform decides whether to
 * install it and commonMain never names compose-auth.
 */
internal expect fun SupabaseClientBuilder.installNativeSignIn(googleWebClientId: String)
