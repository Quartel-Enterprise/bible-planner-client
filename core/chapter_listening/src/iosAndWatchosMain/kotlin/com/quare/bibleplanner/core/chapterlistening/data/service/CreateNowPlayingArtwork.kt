package com.quare.bibleplanner.core.chapterlistening.data.service

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.MediaPlayer.MPMediaItemArtwork
import platform.UIKit.UIImage

@OptIn(ExperimentalForeignApi::class)
internal fun createNowPlayingArtwork(data: NSData): MPMediaItemArtwork? {
    val image = UIImage.imageWithData(data) ?: return null
    return MPMediaItemArtwork(
        boundsSize = image.size,
        requestHandler = { _ -> image },
    )
}
