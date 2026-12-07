package com.quare.bibleplanner.feature.read.presentation.listening

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/*
 * Why: a reader on screen draws its own mini player and tells the end of the sleep timer itself, so the root's mini
 * player steps aside while one shows. Every platform's reader reports it through its ViewModel, so all the roots read
 * the same value. A count, because two readers show at once while one slides over the other.
 */
internal class ShownReaders {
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
