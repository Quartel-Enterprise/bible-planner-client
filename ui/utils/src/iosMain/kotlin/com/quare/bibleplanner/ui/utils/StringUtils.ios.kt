@file:OptIn(ExperimentalComposeUiApi::class)

package com.quare.bibleplanner.ui.utils

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry

/*
 * Why: Compose Multiplatform publishes ClipEntry.withPlainText only in each target's klib, which the appleMain
 * source set can't see.
 */
actual fun String.toClipEntry(): ClipEntry = ClipEntry.withPlainText(this)
