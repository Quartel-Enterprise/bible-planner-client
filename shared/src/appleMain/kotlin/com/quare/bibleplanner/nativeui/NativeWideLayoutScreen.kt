package com.quare.bibleplanner.nativeui

/*
 * Why: the reader and the chapter study change with the shared root's width (LocalIsWideLayout): the study panel opens
 * beside the reader, and the study drops its top bar there. A pane screen that
 * takes the width is both a NativeScreen and NativeWideLayoutAware, which Swift can only return as one type.
 */
interface NativeWideLayoutScreen :
    NativeScreen,
    NativeWideLayoutAware
