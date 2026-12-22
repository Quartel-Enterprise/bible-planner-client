package com.quare.bibleplanner.android.navigation.root.scene

import androidx.navigation3.runtime.contains
import com.quare.bibleplanner.android.designsystem.sheet.SheetForm
import com.quare.bibleplanner.core.model.route.LandscapeDialogPaneKey
import com.quare.bibleplanner.core.model.route.LandscapeSideCardPaneKey

internal fun Map<String, Any>.toSheetForm(windowShape: SheetWindowShape): SheetForm = when {
    windowShape == SheetWindowShape.PORTRAIT -> SheetForm.BOTTOM_SHEET

    LandscapeSideCardPaneKey in this -> when (windowShape) {
        SheetWindowShape.SHORT_LANDSCAPE -> SheetForm.SIDE_CARD
        SheetWindowShape.TABLETOP -> SheetForm.TABLETOP_SHEET
        else -> SheetForm.DIALOG
    }

    LandscapeDialogPaneKey in this -> SheetForm.DIALOG

    else -> SheetForm.BOTTOM_SHEET
}
