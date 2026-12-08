package com.quare.bibleplanner.android.designsystem.layout

import androidx.compose.runtime.compositionLocalOf

/*
 * Why: provided by the dialog scene itself, not by the window's size, so a screen draws dialog chrome only while a
 * dialog holds it: the page still animating out as the window widens stays a page.
 */
val LocalWideDialog = compositionLocalOf<WideDialogHandle?> { null }
