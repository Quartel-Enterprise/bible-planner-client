package com.quare.bibleplanner.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AppForegroundStateHolder {
    val isForeground: StateFlow<Boolean>
        field = MutableStateFlow<Boolean>(false)

    // Why: a window behind another one is still on screen, so coming back to it changes nothing in isForeground.
    val returnCount: StateFlow<Int>
        field = MutableStateFlow<Int>(0)

    fun onForegrounded() {
        isForeground.value = true
    }

    fun onBackgrounded() {
        isForeground.value = false
    }

    fun onReturned() {
        returnCount.value++
    }
}
