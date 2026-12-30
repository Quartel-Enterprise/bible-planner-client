package com.quare.bibleplanner.core.devsignin.di

import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import org.koin.dsl.module
import platform.Foundation.NSBundle

private const val SECRET_INFO_PLIST_KEY = "DevSignInSecret"

/*
 * Why: the secret is an Info.plist key that only a Debug build of the iOS or the Mac app gets, written into the built
 * file from the untracked local.properties (scripts/add-dev-sign-in-secret.sh), so a shipped build offers no test
 * account. Bound over the common module's provider, which gives none.
 */
val appleDevSignInModule = module {
    factory<DevSignInSecretProvider> {
        DevSignInSecretProvider {
            (NSBundle.mainBundle.objectForInfoDictionaryKey(SECRET_INFO_PLIST_KEY) as? String).orEmpty()
        }
    }
}
