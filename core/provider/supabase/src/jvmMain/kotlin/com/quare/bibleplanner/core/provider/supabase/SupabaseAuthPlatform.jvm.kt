package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.auth.AuthConfig
import io.github.jan.supabase.auth.FlowType

internal actual fun AuthConfig.platformConfig() {
    /*
     * Why: the browser comes back to a local address (JvmSignInStarter), which another program could open too. With PKCE
     * it only brings a code, which is worth nothing without the secret this process keeps, and no session of someone else
     * can be handed in. The Supabase redirect allowlist must include http://localhost:**.
     */
    flowType = FlowType.PKCE
}
