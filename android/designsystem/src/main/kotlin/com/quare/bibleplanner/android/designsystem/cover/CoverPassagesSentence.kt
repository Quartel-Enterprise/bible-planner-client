package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R

// Why: null without passages, and with more than the three a book has at most: a sentence that left one out would be wrong.
@Composable
fun coverPassagesSentenceOrNull(references: List<String>): String? = when (references.size) {
    1 -> stringResource(
        R.string.cover_passages_one,
        references[0],
    )

    2 -> stringResource(
        R.string.cover_passages_two,
        references[0],
        references[1],
    )

    3 -> stringResource(
        R.string.cover_passages_three,
        references[0],
        references[1],
        references[2],
    )

    else -> null
}
