package com.quare.bibleplanner.feature.mobileapp.presentation

import bibleplanner.feature.mobile_app.generated.files.BundledFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Why: one code for both stores. It holds DOWNLOAD_URL, a page of the web app (web/public/download) that sends a
 * phone to its own store, so the user never picks between two codes. The image is a file because the link is fixed;
 * a new link needs a new image.
 */
object MobileAppQrCode {
    const val DOWNLOAD_URL = "https://web.bibleplanner.app/download"

    /*
     * Why: Swift calls this from the main actor: without @Throws a read failure would terminate the app, and the PNG's
     * base64 is decoded off it so the UI doesn't hold.
     */
    @Throws(Exception::class)
    suspend fun loadImageBytes(): ByteArray = withContext(Dispatchers.Default) { BundledFiles.readBytes(IMAGE_PATH) }

    private const val IMAGE_PATH = "qr_code_mobile_app_download.png"
}
