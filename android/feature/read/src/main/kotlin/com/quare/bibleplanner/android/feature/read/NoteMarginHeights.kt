package com.quare.bibleplanner.android.feature.read

/*
 * Why: a note taller than its verse makes room under it. The margin goes while a verse is selected, and without that
 * room the verse just touched would move from under the finger, and back once the selection ends.
 */
internal class NoteMarginHeights {
    private val heightByRow = mutableMapOf<String, Int>()

    fun keep(
        rowKey: String,
        height: Int,
    ) {
        heightByRow[rowKey] = height
    }

    fun get(rowKey: String): Int = heightByRow[rowKey] ?: 0
}
