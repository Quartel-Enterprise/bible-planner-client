package com.quare.bibleplanner.core.devsignin.launch

import android.content.Intent

private const val EXTRA_TEST_ACCOUNT = "test_account"

/*
 * Why: `adb shell am start --es test_account pro` opens a debug build of the phone's or the watch's app signed in, and
 * both read it here so the extra's name and the rule below stay one. Reopened from the recents, an activity gets the
 * intent that first launched it again, which must not sign in again an app signed out since.
 */
fun Intent.getLaunchTestAccountName(): String? = if (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) {
    null
} else {
    getStringExtra(EXTRA_TEST_ACCOUNT)
}
