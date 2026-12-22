package com.quare.bibleplanner.core.provider.platform

import android.view.KeyboardShortcutGroup

/*
 * Why: the system asks the activity which keys work now, for the list it shows on Meta + /, while the screen on top is
 * the one that knows them. The screen keeps its group here while its keys work, and takes it back when they stop.
 */
class KeyboardShortcutsHelper {
    private val mutableGroups = mutableListOf<KeyboardShortcutGroup>()
    val groups: List<KeyboardShortcutGroup>
        get() = mutableGroups.toList()

    fun add(group: KeyboardShortcutGroup) {
        mutableGroups += group
    }

    fun remove(group: KeyboardShortcutGroup) {
        mutableGroups -= group
    }
}
