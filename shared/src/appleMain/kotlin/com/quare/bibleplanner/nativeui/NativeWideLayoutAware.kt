package com.quare.bibleplanner.nativeui

/*
 * Why: whether a screen lays out wide (the study panel beside the reader, the chapter study without its top bar,
 * the reader's focused verse option) is decided by the root's width, which a SwiftUI screen can't measure from
 * inside its pane or sheet, so the root hands it over.
 */
fun interface NativeWideLayoutAware {
    fun onWideLayoutChange(isWide: Boolean)
}
