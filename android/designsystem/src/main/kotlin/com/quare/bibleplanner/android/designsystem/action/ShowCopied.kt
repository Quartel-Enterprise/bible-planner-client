package com.quare.bibleplanner.android.designsystem.action

import android.os.Build
import androidx.compose.material3.SnackbarHostState

/*
 * Why: from Android 13 the system confirms every copy itself, and Android asks apps not to show a second confirmation
 * on top of it.
 */
suspend fun SnackbarHostState.showCopied(message: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        showSnackbar(message)
    }
}
