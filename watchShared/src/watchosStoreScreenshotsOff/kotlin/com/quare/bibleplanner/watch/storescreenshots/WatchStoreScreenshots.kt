package com.quare.bibleplanner.watch.storescreenshots

import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiState
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiState

/*
 * Why: the twin of watchosStoreScreenshots' WatchStoreScreenshots, for a Debug app whose framework was built without
 * -Pbibleplanner.storeScreenshots=true, as the KMP plugin of the IDE does: the app still compiles, and only the
 * captures are refused.
 */
object WatchStoreScreenshots {
    @Throws(Exception::class)
    fun start() {
        refuse()
    }

    @Suppress("UNUSED_PARAMETER")
    fun createReader(languageTag: String): WatchReaderUiState.Loaded = refuse()

    @Suppress("UNUSED_PARAMETER")
    fun createListening(languageTag: String): WatchListeningUiState = refuse()

    fun createDayComplete(): WatchDayCompleteUiState.Loaded = refuse()

    @Suppress("UNUSED_PARAMETER")
    fun createEpisodes(languageTag: String): WatchEpisodesUiState = refuse()

    @Suppress("UNUSED_PARAMETER")
    fun createEpisodePlayer(
        languageTag: String,
        coverUrl: String?,
    ): WatchEpisodePlayerUiState = refuse()

    private fun refuse(): Nothing =
        error("This framework has no sample reading: build it with -Pbibleplanner.storeScreenshots=true")
}
