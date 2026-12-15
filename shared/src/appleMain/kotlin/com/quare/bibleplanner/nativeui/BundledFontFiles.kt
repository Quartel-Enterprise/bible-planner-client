package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.model.font.ShareCardFont
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile

private const val TRUE_TYPE_EXTENSION = "ttf"
private const val OPEN_TYPE_EXTENSION = "otf"

/*
 * Why: the fonts ship in the app bundle (iosApp/iosApp/Fonts), as Android ships its copy in res/font, so the
 * SwiftUI reader and share card register the files Core Text reads, with no Compose resource.
 */
internal fun readBundledFont(file: BundledFontFile): NSData? = NSBundle.mainBundle
    .pathForResource(
        name = file.name,
        ofType = file.extension,
    )?.let(NSData::dataWithContentsOfFile)

internal val ReaderFont.bundledFile: BundledFontFile?
    get() = when (this) {
        ReaderFont.LORA -> BundledFontFile(
            name = "lora",
            extension = TRUE_TYPE_EXTENSION,
        )

        ReaderFont.LITERATA -> BundledFontFile(
            name = "literata",
            extension = TRUE_TYPE_EXTENSION,
        )

        ReaderFont.GARAMOND -> BundledFontFile(
            name = "eb_garamond",
            extension = TRUE_TYPE_EXTENSION,
        )

        ReaderFont.CRIMSON -> BundledFontFile(
            name = "crimson_pro",
            extension = TRUE_TYPE_EXTENSION,
        )

        ReaderFont.BITTER -> BundledFontFile(
            name = "bitter",
            extension = TRUE_TYPE_EXTENSION,
        )

        ReaderFont.SYSTEM -> null

        ReaderFont.NUNITO -> BundledFontFile(
            name = "nunito_sans",
            extension = TRUE_TYPE_EXTENSION,
        )

        ReaderFont.ATKINSON -> BundledFontFile(
            name = "atkinson_hyperlegible",
            extension = TRUE_TYPE_EXTENSION,
        )

        ReaderFont.DYSLEXIC -> BundledFontFile(
            name = "open_dyslexic",
            extension = OPEN_TYPE_EXTENSION,
        )
    }

internal val ShareCardFont.bundledFile: BundledFontFile
    get() = when (this) {
        ShareCardFont.LORA -> BundledFontFile(
            name = "lora",
            extension = TRUE_TYPE_EXTENSION,
        )

        ShareCardFont.PLAYFAIR -> BundledFontFile(
            name = "playfair_display",
            extension = TRUE_TYPE_EXTENSION,
        )

        ShareCardFont.DM_SERIF -> BundledFontFile(
            name = "dm_serif_display",
            extension = TRUE_TYPE_EXTENSION,
        )

        ShareCardFont.GARAMOND -> BundledFontFile(
            name = "eb_garamond",
            extension = TRUE_TYPE_EXTENSION,
        )

        ShareCardFont.CAVEAT -> BundledFontFile(
            name = "caveat",
            extension = TRUE_TYPE_EXTENSION,
        )

        ShareCardFont.MONTSERRAT -> BundledFontFile(
            name = "montserrat",
            extension = TRUE_TYPE_EXTENSION,
        )
    }
