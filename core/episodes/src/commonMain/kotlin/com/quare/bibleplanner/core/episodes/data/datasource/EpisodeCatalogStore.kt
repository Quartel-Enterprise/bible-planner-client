package com.quare.bibleplanner.core.episodes.data.datasource

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.episodes.data.dto.SavedEpisodeCatalogDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/*
 * Why: the catalog takes seconds to come from the server, so the last one stays on the device and a screen draws a
 * book's series from it at once. In a data store of its own: it is far larger than the preferences.
 */
internal class EpisodeCatalogStore(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
    private val mediaOrigin: EpisodeMediaOrigin,
    private val dispatcher: CoroutineDispatcher,
) {
    private val catalogKey = stringPreferencesKey("catalog")

    // Why: a full disk or browser storage only costs the next launch its head start, never the catalog just loaded.
    suspend fun save(catalog: List<SeriesDto>) {
        val saved = SavedEpisodeCatalogDto(
            catalog = catalog,
            mediaBaseUrl = mediaOrigin.baseUrl,
        )
        suspendRunCatching {
            withContext(dispatcher) {
                dataStore.write(
                    key = catalogKey,
                    value = json.encodeToString(SavedEpisodeCatalogDto.serializer(), saved),
                )
            }
        }.onFailure { throwable -> Logger.w(throwable) { "Could not save the episode catalog" } }
    }

    // Why: null when none was saved, or when it was saved in a format this version can't read.
    suspend fun findOrNull(): List<SeriesDto>? = suspendRunCatching {
        withContext(dispatcher) {
            dataStore.data.first()[catalogKey]?.let { text ->
                json.decodeFromString(SavedEpisodeCatalogDto.serializer(), text)
            }
        }
    }.onFailure { throwable -> Logger.w(throwable) { "Could not read the saved episode catalog" } }
        .getOrNull()
        ?.let { saved ->
            // Why: the origin the server named in this session is newer than the saved one.
            if (mediaOrigin.baseUrl == null) mediaOrigin.update(saved.mediaBaseUrl)
            saved.catalog
        }
}
