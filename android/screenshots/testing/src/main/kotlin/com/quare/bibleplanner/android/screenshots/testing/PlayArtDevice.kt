package com.quare.bibleplanner.android.screenshots.testing

/**
 * A Play device of the art (DEVICES in compose.mjs): its capture folder and the screen Robolectric draws. The screen is
 * the device's height less the status bar's [STATUS_BAR_HEIGHT_DP], which the capture adds back on top. The tablets lie
 * down, wide enough for the app's two panes, which start at 840 dp.
 */
enum class PlayArtDevice(
    val directory: String,
    val widthDp: Int,
    val heightDp: Int,
    val density: String,
) {
    PHONE(
        directory = "playphone",
        widthDp = 412,
        heightDp = 860,
        density = "xxhdpi",
    ),
    TABLET_7(
        directory = "playtablet7",
        widthDp = 960,
        heightDp = 568,
        density = "xhdpi",
    ),
    TABLET_10(
        directory = "playtablet10",
        widthDp = 1280,
        heightDp = 768,
        density = "xhdpi",
    ),
    ;

    /** Robolectric's qualifiers for the screen: the phone stands up, the tablets lie down. */
    val qualifiers: String
        get() {
            val orientation = if (widthDp > heightDp) "land" else "port"
            return "w${widthDp}dp-h${heightDp}dp-$orientation-$density"
        }
}
