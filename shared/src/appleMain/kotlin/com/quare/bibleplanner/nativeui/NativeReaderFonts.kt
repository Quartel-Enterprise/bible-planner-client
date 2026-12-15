package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.font.ReaderFont
import platform.Foundation.NSData

/*
 * Why: the SwiftUI reader registers the reader fonts the app bundle ships with Core Text, keyed by ReaderFont name, as
 * the reader settings carry it.
 */
object NativeReaderFonts {
    // Why: ReaderFont's module isn't exported, so the reader appearance sheet lists its choices from here.
    val fonts: List<ReaderFont> = ReaderFont.entries

    // Why: suspend and @Throws keep the call Swift makes from the main actor as it was when it read Compose resources.
    @Throws(Exception::class)
    suspend fun load(fontName: String): NSData? = ReaderFont.entries
        .find { font -> font.name == fontName }
        ?.bundledFile
        ?.let(::readBundledFont)
}
