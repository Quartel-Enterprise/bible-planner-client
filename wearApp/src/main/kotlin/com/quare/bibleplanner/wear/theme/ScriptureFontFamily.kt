package com.quare.bibleplanner.wear.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.quare.bibleplanner.wear.R

// Why: the phone reader's default font. Its copy is here because the watch can't depend on :android:designsystem.
internal val scriptureFontFamily: FontFamily = FontFamily(Font(R.font.lora))
