package com.quare.bibleplanner.core.provider.platform.notification

enum class NotificationPermissionStatus {
    GRANTED,

    // Why: the system still shows its prompt.
    CAN_ASK,

    // Why: only the system settings can turn notifications on.
    BLOCKED,
}
