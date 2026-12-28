package com.quare.bibleplanner.android.navigation

import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

object WideDialogMaxWidthKey : NavMetadataKey<Dp>

// Why: a wide dialog that lays its content out side by side asks for more room than the others get.
fun getWideDialogMaxWidth(maxWidth: Dp): Map<String, Any> = metadata { put(WideDialogMaxWidthKey, maxWidth) }
