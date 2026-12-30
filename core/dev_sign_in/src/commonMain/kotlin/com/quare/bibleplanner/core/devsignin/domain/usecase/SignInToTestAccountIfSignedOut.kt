package com.quare.bibleplanner.core.devsignin.domain.usecase

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount

// Why: an account already signed in stays: only its own sign-out puts away what it keeps on the device.
internal fun interface SignInToTestAccountIfSignedOut {
    suspend operator fun invoke(account: TestAccount): Result<Unit>
}
