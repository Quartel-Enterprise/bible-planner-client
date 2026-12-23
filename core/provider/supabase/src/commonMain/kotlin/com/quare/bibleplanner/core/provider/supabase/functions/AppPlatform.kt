package com.quare.bibleplanner.core.provider.supabase.functions

// Why: the functions tell the native Mac app from the JVM desktop one, which can't get an App Check token.
internal enum class AppPlatform(
    val headerValue: String,
) {
    ANDROID(headerValue = "android"),
    IOS(headerValue = "ios"),
    MACOS(headerValue = "macos"),
    WEB(headerValue = "web"),
    DESKTOP(headerValue = "desktop"),
    WEAR_OS(headerValue = "wearos"),
    WATCH_OS(headerValue = "watchos"),
}
