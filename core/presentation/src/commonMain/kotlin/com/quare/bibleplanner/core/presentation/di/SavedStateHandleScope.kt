package com.quare.bibleplanner.core.presentation.di

import androidx.lifecycle.SavedStateHandle
import org.koin.core.scope.Scope

/*
 * Why: only a ViewModel created by a navigation entry gets a saved state from it. SwiftUI and React build theirs
 * with no entry behind it (nothing is defined to ask for), and an owner without a saved state registry makes the
 * handle's creation throw; an empty one stands in for both, since nothing is restored there anyway.
 */
fun Scope.getSavedStateHandleOrEmpty(): SavedStateHandle = try {
    getOrNull<SavedStateHandle>()
} catch (_: IllegalArgumentException) {
    null
} ?: SavedStateHandle()
