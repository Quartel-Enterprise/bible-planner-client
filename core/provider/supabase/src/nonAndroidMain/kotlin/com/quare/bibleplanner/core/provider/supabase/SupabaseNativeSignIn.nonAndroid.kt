package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClientBuilder

/*
 * Why: iOS and macOS sign in with the ID token SwiftUI gets (IdTokenSignIn), the desktop and the web through the browser
 * (JvmSignInStarter, WebSignInStarter), so they have no native sign-in to install.
 */
internal actual fun SupabaseClientBuilder.installNativeSignIn(googleWebClientId: String) {}
