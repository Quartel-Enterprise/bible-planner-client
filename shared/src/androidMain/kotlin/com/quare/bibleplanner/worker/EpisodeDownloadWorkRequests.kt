package com.quare.bibleplanner.worker

import androidx.work.Constraints
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal object EpisodeDownloadWorkRequests {
    private const val KEY_BOOK = "book"
    private const val KEY_EPISODE = "episode"
    private const val KEY_LANGUAGE = "language"
    private const val WORK_NAME_PREFIX = "episode_download"
    private const val NO_EPISODE = -1

    fun getWorkName(key: EpisodeDownloadKeyModel): String =
        "${WORK_NAME_PREFIX}_${key.bookId.name}_${key.episode}_${key.language.name}"

    // Why: expedited so it may run as a foreground service, which Android 12+ refuses to start in the background.
    fun create(key: EpisodeDownloadKeyModel): OneTimeWorkRequest = OneTimeWorkRequestBuilder<EpisodeDownloadWorker>()
        .setInputData(
            Data
                .Builder()
                .putString(KEY_BOOK, key.bookId.name)
                .putInt(KEY_EPISODE, key.episode)
                .putString(KEY_LANGUAGE, key.language.name)
                .build(),
        ).setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .setConstraints(
            Constraints
                .Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build(),
        ).build()

    // Why: a request saved by an older version may name a book or language this one no longer knows.
    fun toKeyOrNull(data: Data): EpisodeDownloadKeyModel? {
        val bookId = BookId.entries.find { book -> book.name == data.getString(KEY_BOOK) } ?: return null
        val language = Language.entries.find { language -> language.name == data.getString(KEY_LANGUAGE) }
            ?: return null
        val episode = data.getInt(KEY_EPISODE, NO_EPISODE).takeIf { number -> number != NO_EPISODE } ?: return null
        return EpisodeDownloadKeyModel(
            bookId = bookId,
            episode = episode,
            language = language,
        )
    }
}
