package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType

// Why: verifying a token an edge function made starts a real session and reports it as a sign-in, as a login does.
suspend fun Auth.signInWithTokenHash(tokenHash: String) {
    verifyEmailOtp(
        type = OtpType.Email.EMAIL,
        tokenHash = tokenHash,
    )
}
