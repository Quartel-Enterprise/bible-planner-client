package com.quare.bibleplanner

import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import org.koin.mp.KoinPlatform

/*
 * Why: called from Swift, after Koin starts, only by a Debug build of the iPhone's or the Mac's app launched with
 * `-TestAccount free|pro` (docs/getting-started.md), so whoever tests the app starts it signed in with no tap.
 */
fun signInToTestAccountAtLaunch(accountName: String) {
    val koin = KoinPlatform.getKoinOrNull() ?: return
    koin.get<SignInToTestAccountAtLaunch>()(accountName)
}
