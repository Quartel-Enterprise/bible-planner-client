package com.quare.bibleplanner.core.provider.supabase.connection

// Why: the browser only says the fetch failed, and shows its own page about the clock when the app is opened.
internal actual fun Throwable.isWrongClockFailure(): Boolean = false
