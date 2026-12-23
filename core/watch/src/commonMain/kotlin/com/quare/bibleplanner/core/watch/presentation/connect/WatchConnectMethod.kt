package com.quare.bibleplanner.core.watch.presentation.connect

internal enum class WatchConnectMethod(
    val analyticsValue: String,
) {
    PAIRED_PHONE(analyticsValue = "paired_phone"),
    CODE(analyticsValue = "code"),
}
