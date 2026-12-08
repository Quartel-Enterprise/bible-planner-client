package com.quare.bibleplanner.nativeui

// Why: the selection panel sits beside the reader on wide screens and over its bottom on narrow ones.
interface NativeVerseSelectionScreen :
    NativeScreen,
    NativeWideLayoutAware
