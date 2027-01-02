package com.quare.bibleplanner.android.designsystem.connection

import androidx.annotation.StringRes
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

@get:StringRes
val ConnectionFailureCause.titleRes: Int
    get() = when (this) {
        ConnectionFailureCause.SERVER -> R.string.connection_server_title
        ConnectionFailureCause.OFFLINE -> R.string.connection_offline_title
        ConnectionFailureCause.UNCONFIRMED -> R.string.connection_unconfirmed_title
        ConnectionFailureCause.SLOW_NETWORK -> R.string.connection_slow_title
        ConnectionFailureCause.CAPTIVE_PORTAL -> R.string.connection_portal_title
        ConnectionFailureCause.WRONG_CLOCK -> R.string.connection_clock_title
    }

@get:StringRes
val ConnectionFailureCause.messageRes: Int
    get() = when (this) {
        ConnectionFailureCause.SERVER -> R.string.connection_server_message
        ConnectionFailureCause.OFFLINE -> R.string.connection_offline_message
        ConnectionFailureCause.UNCONFIRMED -> R.string.connection_unconfirmed_message
        ConnectionFailureCause.SLOW_NETWORK -> R.string.connection_slow_message
        ConnectionFailureCause.CAPTIVE_PORTAL -> R.string.connection_portal_message
        ConnectionFailureCause.WRONG_CLOCK -> R.string.connection_clock_message
    }

// Why: null is a failure the person can't fix in the settings, whose button tries again.
@get:StringRes
val ConnectionFailureCause.fixLabelResOrNull: Int?
    get() = when (this) {
        ConnectionFailureCause.OFFLINE -> R.string.connection_connect

        ConnectionFailureCause.CAPTIVE_PORTAL -> R.string.connection_open_portal

        ConnectionFailureCause.WRONG_CLOCK -> R.string.connection_open_clock

        ConnectionFailureCause.SERVER,
        ConnectionFailureCause.UNCONFIRMED,
        ConnectionFailureCause.SLOW_NETWORK,
        -> null
    }
