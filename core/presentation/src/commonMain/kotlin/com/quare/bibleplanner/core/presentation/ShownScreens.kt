package com.quare.bibleplanner.core.presentation

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/*
 * Why: a root mini player steps aside while a screen that draws its own controls shows (a reader, the episode player).
 * Every platform's screen reports it through its ViewModel, so all the roots read the same value. A count, because two
 * of them show at once while one slides over the other. Each feature keeps its own subclass, bound as a single.
 */
abstract class ShownScreens {
    private val count = MutableStateFlow(0)

    val isAnyShown: Boolean
        get() = count.value > 0

    fun observeIsAnyShown(): Flow<Boolean> = count
        .map { shown -> shown > 0 }
        .distinctUntilChanged()

    fun show() {
        count.update { shown -> shown + 1 }
    }

    fun hide() {
        count.update { shown -> (shown - 1).coerceAtLeast(0) }
    }
}
