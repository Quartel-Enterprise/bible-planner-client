package com.quare.bibleplanner.feature.donation.pixqr.presentation

import bibleplanner.feature.donation.pix_qr.generated.files.BundledFiles
import com.quare.bibleplanner.core.utils.shareContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Why: the PIX QR code image every UI draws and shares, and the share itself, in one place, so the Compose dialog and
 * the SwiftUI sheet share the same image through the same platform share sheet.
 */
object PixQrCode {
    /*
     * Why: Swift calls these from the main actor: without @Throws a read failure would terminate the app, and the PNG's
     * base64 is decoded off it so the UI doesn't hold.
     */
    @Throws(Exception::class)
    suspend fun loadImageBytes(): ByteArray = withContext(Dispatchers.Default) { BundledFiles.readBytes(IMAGE_PATH) }

    @Throws(Exception::class)
    suspend fun share(message: String) {
        shareContent(message, loadImageBytes())
    }

    private const val IMAGE_PATH = "qr_code_pix_share.png"
}
