package com.quare.bibleplanner.android.feature.legal

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val textColumnMaxWidth = 640.dp

// Why: one column of text at every size, no wider than a line is comfortable to read; it only centers in a wide window.
internal fun Modifier.legalTextColumn(): Modifier = widthIn(max = textColumnMaxWidth).fillMaxWidth()
