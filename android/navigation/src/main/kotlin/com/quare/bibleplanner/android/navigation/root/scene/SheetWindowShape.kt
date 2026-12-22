package com.quare.bibleplanner.android.navigation.root.scene

enum class SheetWindowShape {
    PORTRAIT,
    LANDSCAPE,

    // Why: a phone on its side, too low for a dialog.
    SHORT_LANDSCAPE,

    // Why: standing half open, where a sheet already takes the half that lies flat.
    TABLETOP,
}
