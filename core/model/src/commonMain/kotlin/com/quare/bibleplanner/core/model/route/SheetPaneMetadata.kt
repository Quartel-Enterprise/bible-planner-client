package com.quare.bibleplanner.core.model.route

import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

object SheetPaneKey : NavMetadataKey<Boolean>

fun getSheetPane(): Map<String, Any> = metadata { put(SheetPaneKey, true) }

object LandscapeDialogPaneKey : NavMetadataKey<Boolean>

// Why: a sheet with this metadata is drawn as a dialog on a window wider than tall.
fun getLandscapeDialogPane(): Map<String, Any> = metadata { put(LandscapeDialogPaneKey, true) }
