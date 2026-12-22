package com.quare.bibleplanner.core.episodes.data.datasource

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeLanguageDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesPartDto
import com.quare.bibleplanner.core.episodes.data.mapper.createEpisodesJson
import com.quare.bibleplanner.core.episodes.fake.FaultyPreferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodeCatalogStoreTest {
    private val genesis = SeriesDto(
        book = "genesis",
        parts = listOf(
            SeriesPartDto(
                id = "origins",
                title = "As origens",
                episodes = listOf(
                    1,
                    4,
                ),
            ),
        ),
        episodeCount = 16,
        episodes = listOf(
            SeriesEpisodeDto(
                number = 0,
                chapters = null,
                version = 1,
                path = null,
                languages = mapOf(
                    "pt-BR" to SeriesEpisodeLanguageDto(
                        title = "Antes de começar",
                        seconds = 281,
                    ),
                ),
            ),
            SeriesEpisodeDto(
                number = 1,
                chapters = listOf(
                    1,
                    2,
                ),
                version = 3,
                path = "01/v3",
                languages = emptyMap(),
            ),
        ),
        cover = "00/v1/cover.webp",
    )
    private val exodus = SeriesDto(
        book = "exodus",
        parts = emptyList(),
        episodeCount = 13,
        episodes = emptyList(),
        cover = null,
    )
    private val dataStore = FaultyPreferencesDataStore()
    private lateinit var mediaOrigin: EpisodeMediaOrigin
    private lateinit var store: EpisodeCatalogStore

    @Test
    fun `GIVEN a catalog saved in an earlier session WHEN finding it THEN returns every series as saved`() = runTest {
        // Given
        val catalog = listOf(
            genesis,
            exodus,
        )
        saveInEarlierSession(
            catalog = catalog,
            mediaBaseUrl = SAVED_ORIGIN,
        )
        prepareScenario()

        // When
        val found = store.findOrNull()

        // Then
        assertEquals(catalog, found)
    }

    @Test
    fun `GIVEN nothing saved WHEN finding the catalog THEN returns null`() = runTest {
        // Given
        prepareScenario()

        // When
        val found = store.findOrNull()

        // Then
        assertNull(found)
        assertNull(mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN an empty catalog saved WHEN finding it THEN returns an empty catalog instead of null`() = runTest {
        // Given
        prepareScenario()
        store.save(emptyList())

        // When
        val found = store.findOrNull()

        // Then
        assertEquals(emptyList(), found)
    }

    @Test
    fun `GIVEN a saved catalog WHEN saving another THEN only the later one is found`() = runTest {
        // Given
        prepareScenario()
        store.save(listOf(genesis))

        // When
        store.save(listOf(exodus))

        // Then
        assertEquals(listOf(exodus), store.findOrNull())
    }

    @Test
    fun `GIVEN a catalog saved with its media origin WHEN finding it in a new session THEN restores the origin`() =
        runTest {
            // Given
            saveInEarlierSession(
                catalog = listOf(genesis),
                mediaBaseUrl = SAVED_ORIGIN,
            )
            prepareScenario()

            // When
            store.findOrNull()

            // Then
            assertEquals(SAVED_ORIGIN, mediaOrigin.baseUrl)
        }

    @Test
    fun `GIVEN an origin learned in this session WHEN finding an older catalog THEN keeps the learned origin`() =
        runTest {
            // Given
            saveInEarlierSession(
                catalog = listOf(genesis),
                mediaBaseUrl = SAVED_ORIGIN,
            )
            prepareScenario(mediaBaseUrl = LEARNED_ORIGIN)

            // When
            val found = store.findOrNull()

            // Then
            assertEquals(listOf(genesis), found)
            assertEquals(LEARNED_ORIGIN, mediaOrigin.baseUrl)
        }

    @Test
    fun `GIVEN a catalog saved with no known origin WHEN finding it THEN returns it and the origin stays unknown`() =
        runTest {
            // Given
            saveInEarlierSession(
                catalog = listOf(genesis),
                mediaBaseUrl = null,
            )
            prepareScenario()

            // When
            val found = store.findOrNull()

            // Then
            assertEquals(listOf(genesis), found)
            assertNull(mediaOrigin.baseUrl)
        }

    @Test
    fun `GIVEN a corrupt saved value WHEN finding the catalog THEN returns null`() = runTest {
        // Given
        prepareScenario()
        store.save(listOf(genesis))
        overwriteSavedValue("""{"catalog": [{"book": "gen""")

        // When
        val found = store.findOrNull()

        // Then
        assertNull(found)
    }

    @Test
    fun `GIVEN a value saved in the format of another version WHEN finding the catalog THEN returns null`() = runTest {
        // Given
        prepareScenario()
        store.save(listOf(genesis))
        overwriteSavedValue("""{"catalog": [{"slug": "genesis", "total": 16}], "media_base_url": "$SAVED_ORIGIN"}""")

        // When
        val found = store.findOrNull()

        // Then
        assertNull(found)
    }

    @Test
    fun `GIVEN a saved value that cannot be read WHEN saving a catalog THEN it is found again`() = runTest {
        // Given
        prepareScenario()
        store.save(listOf(genesis))
        overwriteSavedValue("not json")

        // When
        store.save(listOf(exodus))

        // Then
        assertEquals(listOf(exodus), store.findOrNull())
    }

    @Test
    fun `GIVEN a data store that fails to read WHEN finding the catalog THEN returns null`() = runTest {
        // Given
        prepareScenario()
        store.save(listOf(genesis))
        dataStore.readError = IOException("broken disk")

        // When
        val found = store.findOrNull()

        // Then
        assertNull(found)
    }

    @Test
    fun `GIVEN a data store that fails to write WHEN saving a catalog THEN does not fail and keeps the previous one`() =
        runTest {
            // Given
            prepareScenario()
            store.save(listOf(genesis))
            dataStore.writeError = IOException("full disk")

            // When
            val result = runCatching { store.save(listOf(exodus)) }

            // Then
            assertTrue(result.isSuccess)
            assertEquals(listOf(genesis), store.findOrNull())
        }

    @Test
    fun `GIVEN a read that is cancelled WHEN finding the catalog THEN propagates the cancellation`() = runTest {
        // Given
        prepareScenario()
        dataStore.readError = CancellationException("cancelled")

        // When
        val result = runCatching { store.findOrNull() }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a write that is cancelled WHEN saving a catalog THEN propagates the cancellation`() = runTest {
        // Given
        prepareScenario()
        dataStore.writeError = CancellationException("cancelled")

        // When
        val result = runCatching { store.save(listOf(genesis)) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    private suspend fun TestScope.saveInEarlierSession(
        catalog: List<SeriesDto>,
        mediaBaseUrl: String?,
    ) {
        prepareScenario(mediaBaseUrl)
        store.save(catalog)
    }

    // The key is read from the data store, so the value replaced is always the one the store wrote.
    private suspend fun overwriteSavedValue(text: String) {
        val savedKey = dataStore.data
            .first()
            .asMap()
            .keys
            .single()
        dataStore.edit { preferences -> preferences[stringPreferencesKey(savedKey.name)] = text }
    }

    // Each call is a new session over the same data store.
    private fun TestScope.prepareScenario(mediaBaseUrl: String? = null) {
        mediaOrigin = EpisodeMediaOrigin().apply { update(mediaBaseUrl) }
        store = EpisodeCatalogStore(
            dataStore = dataStore,
            json = createEpisodesJson(Json { ignoreUnknownKeys = true }),
            mediaOrigin = mediaOrigin,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
    }

    private companion object {
        const val SAVED_ORIGIN = "https://old-media.bibleplanner.app"
        const val LEARNED_ORIGIN = "https://media.bibleplanner.app"
    }
}
