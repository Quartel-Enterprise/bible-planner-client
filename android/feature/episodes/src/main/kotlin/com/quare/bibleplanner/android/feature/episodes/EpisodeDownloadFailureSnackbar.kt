package com.quare.bibleplanner.android.feature.episodes

import android.content.Context
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage

// Why: the series screen and the player say a failed download alike, a full disk apart from any other failure.
internal fun AppSnackbarController.showEpisodeDownloadFailure(
    context: Context,
    isNoStorage: Boolean,
) {
    show(
        AppSnackbarMessage.Text(
            text = context.getString(
                if (isNoStorage) R.string.episodes_download_no_storage else R.string.episodes_download_failed,
            ),
            isDismissible = true,
        ),
    )
}
