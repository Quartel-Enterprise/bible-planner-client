package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.model.font.ShareCardFont
import kotlinx.serialization.Serializable

/*
 * Why: the app draws the card, so what it shows crosses instead of an image. streakDays is null while the streak isn't
 * on the card, and hasStreak says whether there is one to put there.
 */
@Serializable
internal data class ShareImageState(
    val isReady: Boolean,
    val quote: String,
    val reference: String,
    val versionAbbreviation: String,
    val fileName: String,
    val colors: CardColorsState,
    val backgrounds: List<CardBackgroundState>,
    val font: ShareCardFont,
    val fonts: List<ShareCardFont>,
    val hasStreak: Boolean,
    val streakDays: Int?,
    val hasWatermark: Boolean,
)
