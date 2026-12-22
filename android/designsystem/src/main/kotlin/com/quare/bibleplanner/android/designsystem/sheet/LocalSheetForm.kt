package com.quare.bibleplanner.android.designsystem.sheet

import androidx.compose.runtime.compositionLocalOf

// Why: the scene that holds a sheet decides its form; the sheet only draws it.
val LocalSheetForm = compositionLocalOf { SheetForm.BOTTOM_SHEET }
