package com.quare.bibleplanner.android.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R

private const val BYTES_IN_MEGABYTE = 1_000_000
private const val DECIMAL_PLACE = 10

@Composable
fun megabytesText(bytes: Long): String = stringResource(
    R.string.megabytes_size,
    bytes / BYTES_IN_MEGABYTE,
    bytes % BYTES_IN_MEGABYTE * DECIMAL_PLACE / BYTES_IN_MEGABYTE,
)
