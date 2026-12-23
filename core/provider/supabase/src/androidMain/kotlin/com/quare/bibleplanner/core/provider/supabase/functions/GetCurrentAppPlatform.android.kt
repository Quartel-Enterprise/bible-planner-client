package com.quare.bibleplanner.core.provider.supabase.functions

import com.quare.bibleplanner.core.utils.isRunningOnWatch

internal actual fun getCurrentAppPlatform(): AppPlatform = if (isRunningOnWatch) {
    AppPlatform.WEAR_OS
} else {
    AppPlatform.ANDROID
}
