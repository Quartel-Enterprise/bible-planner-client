package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: only a run from a checkout has the secret's file, so an installed app keeps the shared provider, which has none.
internal fun createWindowsDevSignInModule(secret: String?): Module = module {
    if (secret != null) {
        factory<DevSignInSecretProvider> { DevSignInSecretProvider { secret } }
    }
}
