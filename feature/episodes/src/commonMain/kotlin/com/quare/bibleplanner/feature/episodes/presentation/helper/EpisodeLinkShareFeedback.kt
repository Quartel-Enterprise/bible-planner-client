package com.quare.bibleplanner.feature.episodes.presentation.helper

import bibleplanner.feature.episodes.generated.strings.BundledStrings
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareMethod

/*
 * Why: the stage's menu closes as it copies the link, so the root's snackbar says the copy was made (the iPad and the
 * Mac). A share sheet speaks for itself, and the web, which watches no root snackbar, shows its own message.
 */
internal class EpisodeLinkShareFeedback(
    private val appSnackbarController: AppSnackbarController,
) {
    fun onShared(method: EpisodeLinkShareMethod) {
        if (method != EpisodeLinkShareMethod.CLIPBOARD) return
        appSnackbarController.show(
            AppSnackbarMessage.Resource(
                key = COPIED_MESSAGE_KEY,
                loadText = { BundledStrings.episode_link_copied.read() },
                isDismissible = true,
            ),
        )
    }

    private companion object {
        const val COPIED_MESSAGE_KEY = "episode_link_copied"
    }
}
