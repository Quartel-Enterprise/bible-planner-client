package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@Composable
internal fun BookDetailsBackIcon(isInSidePanel: Boolean) {
    // Why: a panel beside the list is closed, not gone back from: the list never left.
    Icon(
        imageVector = if (isInSidePanel) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = stringResource(
            if (isInSidePanel) R.string.book_details_close else R.string.book_details_back,
        ),
    )
}

@Composable
internal fun BookDetailsFavoriteIcon(
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
        contentDescription = stringResource(R.string.book_details_favorite),
        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}
