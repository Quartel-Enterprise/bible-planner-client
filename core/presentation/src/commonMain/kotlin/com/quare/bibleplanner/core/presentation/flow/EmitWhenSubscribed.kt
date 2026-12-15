package com.quare.bibleplanner.core.presentation.flow

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first

/*
 * Why: a shared flow with no subscriber drops what it emits, so a value raised before its UI watches (at launch, or
 * while a screen covers it) waits for the next subscriber instead.
 */
suspend fun <T> MutableSharedFlow<T>.emitWhenSubscribed(value: T) {
    subscriptionCount.first { count -> count > 0 }
    emit(value)
}
