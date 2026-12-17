package com.quare.bibleplanner.core.model.route

import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

object WideDialogPaneKey : NavMetadataKey<Boolean>

// Why: on wide windows an entry with this metadata is drawn as a dialog over the screen below it.
fun getWideDialogPane(): Map<String, Any> = metadata { put(WideDialogPaneKey, true) }
