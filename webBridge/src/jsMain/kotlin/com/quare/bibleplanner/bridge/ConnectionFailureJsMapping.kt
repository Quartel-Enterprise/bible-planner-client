package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

// Why: null is a failure with another reason, which each screen tells with its own generic text.
internal fun ConnectionFailureCause.toJsKey(): String = when (this) {
    ConnectionFailureCause.SERVER -> "server"
    ConnectionFailureCause.OFFLINE -> "offline"
    ConnectionFailureCause.UNCONFIRMED -> "unconfirmed"
}
