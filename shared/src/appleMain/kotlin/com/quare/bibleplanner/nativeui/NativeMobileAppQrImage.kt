package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.utils.toNSData
import com.quare.bibleplanner.feature.mobileapp.presentation.MobileAppQrCode
import platform.Foundation.NSData

/*
 * Why: the code to get the phone app ships as :feature:mobile_app's bundled file, so the SwiftUI sheet draws the same
 * image the web does, as Data, instead of keeping a copy in the app's assets.
 */
object NativeMobileAppQrImage {
    // Why: Swift calls this from the main actor; without @Throws a resource read failure would terminate the app.
    @Throws(Exception::class)
    suspend fun load(): NSData = MobileAppQrCode.loadImageBytes().toNSData()
}
