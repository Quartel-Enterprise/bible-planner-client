package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel

/*
 * Why: the app draws the photo from its own file, and the ViewModel only keeps its bytes. A new photo in the card is the
 * last one picked, and one that didn't load leaves the photo that was there with its own file.
 */
internal class CardPhoto {
    private var pickedPath: String? = null
    private var shownPath: String? = null
    private var shown: ShareCardBackgroundUiModel.Photo? = null

    fun pick(path: String) {
        pickedPath = path
    }

    fun pathOrNull(background: ShareCardBackgroundUiModel): String? {
        val photo = background as? ShareCardBackgroundUiModel.Photo ?: return null
        if (photo !== shown) {
            shown = photo
            shownPath = pickedPath
        }
        return shownPath
    }
}
