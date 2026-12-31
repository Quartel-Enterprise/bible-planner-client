package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingArtworkModel
import kotlinx.cinterop.UnsafeNumber
import platform.Foundation.NSData
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionDataTask
import platform.Foundation.dataTaskWithURL
import platform.MediaPlayer.MPMediaItemArtwork
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/*
 * Why: the system takes the picture as decoded image data, so it is downloaded and decoded off the main thread, once
 * per cacheKey: Now Playing is republished every second, and a renewed grant changes the URL but not the picture.
 * Everything but the download and the decoding runs on the main thread.
 */
internal class NowPlayingArtworkLoader(
    private val createArtwork: (NSData) -> MPMediaItemArtwork?,
    private val onLoaded: () -> Unit,
) {
    private val successfulStatusCodes = 200L..299L
    private var loadedKey: String? = null
    private var loadedArtwork: MPMediaItemArtwork? = null
    private var requestedUrl: String? = null
    private var task: NSURLSessionDataTask? = null

    // Why: a picture that failed to load is asked for again only with a new URL, not on every second's republish.
    fun artworkFor(requested: NowPlayingArtworkModel?): MPMediaItemArtwork? {
        if (requested == null) {
            reset()
            return null
        }
        if (requested.cacheKey == loadedKey) return loadedArtwork
        if (requested.url != requestedUrl) load(requested)
        return null
    }

    fun reset() {
        task?.cancel()
        task = null
        requestedUrl = null
        loadedKey = null
        loadedArtwork = null
    }

    @OptIn(UnsafeNumber::class)
    private fun load(requested: NowPlayingArtworkModel) {
        reset()
        requestedUrl = requested.url
        val url = NSURL.URLWithString(requested.url) ?: return
        val dataTask = NSURLSession.sharedSession.dataTaskWithURL(url) { data, response, _ ->
            val statusCode = (response as? NSHTTPURLResponse)?.statusCode?.toLong()
            // Why: a downloaded episode's picture is a file, whose answer has no HTTP status; a missing one has no data.
            val isSuccessful = url.fileURL || statusCode in successfulStatusCodes
            // Why: an exception escaping this block crashes the app; a picture that fails to decode is left out.
            val artwork = data
                ?.takeIf { isSuccessful }
                ?.let { bytes -> runCatching { createArtwork(bytes) }.getOrNull() }
            dispatch_async(dispatch_get_main_queue()) {
                if (artwork != null && requestedUrl == requested.url) {
                    loadedKey = requested.cacheKey
                    loadedArtwork = artwork
                    task = null
                    onLoaded()
                }
            }
        }
        task = dataTask
        dataTask.resume()
    }
}
