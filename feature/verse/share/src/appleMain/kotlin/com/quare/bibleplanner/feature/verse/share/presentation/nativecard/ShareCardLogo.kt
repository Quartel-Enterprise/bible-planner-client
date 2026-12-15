package com.quare.bibleplanner.feature.verse.share.presentation.nativecard

import bibleplanner.feature.verse.share.generated.files.BundledFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Why: the watermark's logo ships once, in this module's bundled files, so the SwiftUI card draws the same file.
object ShareCardLogo {
    /*
     * Why: Swift calls this from the main actor, so the base64 is decoded off it; without @Throws a read failure would
     * terminate the app.
     */
    @Throws(Exception::class)
    suspend fun loadImageBytes(): ByteArray = withContext(Dispatchers.Default) { BundledFiles.readBytes(IMAGE_PATH) }

    private const val IMAGE_PATH = "bible_planner_logo.png"
}
