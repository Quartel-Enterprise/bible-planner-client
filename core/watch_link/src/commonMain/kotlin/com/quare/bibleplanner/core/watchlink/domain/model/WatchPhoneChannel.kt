package com.quare.bibleplanner.core.watchlink.domain.model

// Why: what the phone's app and the watch's agree on. The capability is repeated in androidApp's res/values/wear.xml.
object WatchPhoneChannel {
    const val PHONE_APP_CAPABILITY = "bible_planner_phone_app"
    const val APPROVE_PATH = "/watch-link/approve"
    const val LOGIN_URL = "bibleplanner://login"
    const val PLANS_URL = "bibleplanner://plans"
    const val PRO_URL = "bibleplanner://pro"
}
