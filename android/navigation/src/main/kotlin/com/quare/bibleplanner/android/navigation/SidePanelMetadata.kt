package com.quare.bibleplanner.android.navigation

import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

object MainListPaneKey : NavMetadataKey<Boolean>

object BookDetailPaneKey : NavMetadataKey<String>

fun getMainListPane(): Map<String, Any> = metadata { put(MainListPaneKey, true) }

fun getBookDetailPane(bookId: String): Map<String, Any> = metadata { put(BookDetailPaneKey, bookId) }
