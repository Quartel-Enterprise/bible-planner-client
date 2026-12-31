package com.quare.bibleplanner.core.provider.room.dao

/*
 * Why: value keys are mirrored here only while their *_SYNC_ENABLED flag is on;
 * DataStore stays the render source, so turning a flag off keeps each device's value.
 */
object SyncedPreferenceKeys {
    const val THEME_SYNC_ENABLED = "theme_sync_enabled"
    const val APP_THEME = "app_theme"
    const val THEME_CONTRAST = "theme_contrast"
    const val DYNAMIC_COLORS_ENABLED = "dynamic_colors_enabled"

    const val LANGUAGE_SYNC_ENABLED = "language_sync_enabled"
    const val APP_LANGUAGE = "app_language"

    const val STUDY_SUGGESTION_SYNC_ENABLED = "study_suggestion_sync_enabled"
    const val STUDY_SUGGESTION_ENABLED = "study_suggestion_enabled"
    const val STUDY_SUGGESTION_MODE = "study_suggestion_mode"

    // Why: on until turned off, unlike the others: the version was synced before there was a switch for it.
    const val BIBLE_VERSION_SYNC_ENABLED = "bible_version_sync_enabled"

    // Why: each device reads in it once it has it downloaded.
    const val SELECTED_BIBLE_VERSION = "selected_bible_version"

    // Why: always synced, followed by the book's slug; its value is how many episodes the series had when celebrated.
    const val EPISODE_SERIES_CELEBRATED_PREFIX = "episode_series_celebrated_"

    /*
     * Why: always synced, followed by the book's slug; its value is when the book's last chapter had been read, so
     * finishing the book again earns its cover's finale again.
     */
    const val BOOK_FINALE_SEEN_PREFIX = "book_finale_seen_"
}
