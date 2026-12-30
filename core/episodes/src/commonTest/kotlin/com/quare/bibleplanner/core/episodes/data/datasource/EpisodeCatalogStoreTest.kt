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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
                thumbnail = null,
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
                thumbnail = "01/v4/cover.webp",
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
        saveInEarlierSession(
            catalog = emptyList(),
            mediaBaseUrl = null,
        )
        prepareScenario()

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
        assertEquals(listOf(exodus), findInNewSession())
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
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = null,
        )
        overwriteSavedValue("""{"catalog": [{"book": "gen""")
        prepareScenario()

        // When
        val found = store.findOrNull()

        // Then
        assertNull(found)
    }

    @Test
    fun `GIVEN a value saved in the format of another version WHEN finding the catalog THEN returns null`() = runTest {
        // Given
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = null,
        )
        overwriteSavedValue("""{"catalog": [{"slug": "genesis", "total": 16}], "media_base_url": "$SAVED_ORIGIN"}""")
        prepareScenario()

        // When
        val found = store.findOrNull()

        // Then
        assertNull(found)
    }

    @Test
    fun `GIVEN a catalog saved before episodes had drawings WHEN finding it THEN returns its episodes without one`() =
        runTest {
            // Given
            val olderCatalog = listOf(
                exodus.copy(episodes = listOf(genesis.episodes.last().copy(thumbnail = null))),
            )
            saveInEarlierSession(
                catalog = listOf(genesis),
                mediaBaseUrl = null,
            )
            overwriteSavedValue(
                """{"catalog": [{"book": "exodus", "parts": [], "episodeCount": 13, "episodes": [{"number": 1, """ +
                    """"chapters": [1, 2], "version": 3, "path": "01/v3", "languages": {}}]}]}""",
            )
            prepareScenario()

            // When
            val found = store.findOrNull()

            // Then
            assertEquals(olderCatalog, found)
        }

    @Test
    fun `GIVEN a saved value that cannot be read WHEN saving a catalog THEN it is found again`() = runTest {
        // Given
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = null,
        )
        overwriteSavedValue("not json")
        prepareScenario()

        // When
        store.save(listOf(exodus))

        // Then
        assertEquals(listOf(exodus), store.findOrNull())
        assertEquals(listOf(exodus), findInNewSession())
    }

    @Test
    fun `GIVEN a data store that fails to read WHEN finding the catalog THEN returns null`() = runTest {
        // Given
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = null,
        )
        prepareScenario()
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

    @Test
    fun `GIVEN a saved catalog already found WHEN finding it again THEN does not read the data store again`() =
        runTest {
            // Given
            saveInEarlierSession(
                catalog = listOf(genesis),
                mediaBaseUrl = SAVED_ORIGIN,
            )
            prepareScenario()
            store.findOrNull()

            // When
            val found = store.findOrNull()

            // Then
            assertEquals(listOf(genesis), found)
            assertEquals(1, dataStore.readAttempts)
        }

    @Test
    fun `GIVEN an empty catalog already found WHEN finding it again THEN does not read the data store again`() =
        runTest {
            // Given
            saveInEarlierSession(
                catalog = emptyList(),
                mediaBaseUrl = null,
            )
            prepareScenario()
            store.findOrNull()

            // When
            val found = store.findOrNull()

            // Then
            assertEquals(emptyList(), found)
            assertEquals(1, dataStore.readAttempts)
        }

    @Test
    fun `GIVEN a saved catalog WHEN two books look for it at once THEN reads the data store once`() = runTest {
        // Given
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = SAVED_ORIGIN,
        )
        prepareScenario()

        // When
        val found = List(2) { async { store.findOrNull() } }.awaitAll()

        // Then
        assertEquals(
            listOf(
                listOf(genesis),
                listOf(genesis),
            ),
            found,
        )
        assertEquals(1, dataStore.readAttempts)
    }

    @Test
    fun `GIVEN nothing found at first WHEN finding again after a catalog is there THEN returns it`() = runTest {
        // Given
        prepareScenario()
        val emptyHandedStore = store
        emptyHandedStore.findOrNull()
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = SAVED_ORIGIN,
        )

        // When
        val found = emptyHandedStore.findOrNull()

        // Then
        assertEquals(listOf(genesis), found)
    }

    @Test
    fun `GIVEN a read that failed WHEN finding again once the data store reads THEN returns the catalog`() = runTest {
        // Given
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = SAVED_ORIGIN,
        )
        prepareScenario()
        dataStore.readError = IOException("broken disk")
        store.findOrNull()
        dataStore.readError = null

        // When
        val found = store.findOrNull()

        // Then
        assertEquals(listOf(genesis), found)
        assertEquals(SAVED_ORIGIN, mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN a catalog saved WHEN saving the same one again THEN writes nothing`() = runTest {
        // Given
        prepareScenario(mediaBaseUrl = SAVED_ORIGIN)
        store.save(listOf(genesis))

        // When
        store.save(listOf(genesis.copy()))

        // Then
        assertEquals(1, dataStore.writeAttempts)
    }

    @Test
    fun `GIVEN a catalog read from an earlier session WHEN saving the same one THEN writes nothing`() = runTest {
        // Given
        saveInEarlierSession(
            catalog = listOf(genesis),
            mediaBaseUrl = SAVED_ORIGIN,
        )
        val writesOfEarlierSession = dataStore.writeAttempts
        prepareScenario()
        store.findOrNull()

        // When
        store.save(listOf(genesis))

        // Then
        assertEquals(writesOfEarlierSession, dataStore.writeAttempts)
    }

    @Test
    fun `GIVEN a new media origin WHEN saving the same series again THEN a new session has the new origin`() = runTest {
        // Given
        prepareScenario(mediaBaseUrl = SAVED_ORIGIN)
        store.save(listOf(genesis))
        mediaOrigin.update(LEARNED_ORIGIN)

        // When
        store.save(listOf(genesis))

        // Then
        val newSessionOrigin = EpisodeMediaOrigin()
        assertEquals(listOf(genesis), createStore(newSessionOrigin).findOrNull())
        assertEquals(LEARNED_ORIGIN, newSessionOrigin.baseUrl)
    }

    @Test
    fun `GIVEN a save that failed WHEN saving the same catalog again THEN writes it`() = runTest {
        // Given
        prepareScenario()
        store.save(listOf(genesis))
        dataStore.writeError = IOException("full disk")
        store.save(listOf(exodus))
        dataStore.writeError = null

        // When
        store.save(listOf(exodus))

        // Then
        assertEquals(listOf(exodus), store.findOrNull())
        assertEquals(listOf(exodus), findInNewSession())
    }

    @Test
    fun `GIVEN a save that was cancelled WHEN saving the same catalog again THEN writes it`() = runTest {
        // Given
        prepareScenario()
        dataStore.writeError = CancellationException("cancelled")
        runCatching { store.save(listOf(genesis)) }
        dataStore.writeError = null

        // When
        store.save(listOf(genesis))

        // Then
        assertEquals(listOf(genesis), findInNewSession())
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

    // What the data store holds, not what the store under test remembers.
    private suspend fun TestScope.findInNewSession(): List<SeriesDto>? = createStore(EpisodeMediaOrigin()).findOrNull()

    private fun TestScope.createStore(origin: EpisodeMediaOrigin): EpisodeCatalogStore = EpisodeCatalogStore(
        dataStore = dataStore,
        json = createEpisodesJson(Json { ignoreUnknownKeys = true }),
        mediaOrigin = origin,
        dispatcher = StandardTestDispatcher(testScheduler),
    )

    // Each call is a new session over the same data store.
    private fun TestScope.prepareScenario(mediaBaseUrl: String? = null) {
        mediaOrigin = EpisodeMediaOrigin().apply { update(mediaBaseUrl) }
        store = createStore(mediaOrigin)
    }

    private companion object {
        const val SAVED_ORIGIN = "https://old-media.bibleplanner.app"
        const val LEARNED_ORIGIN = "https://media.bibleplanner.app"
    }
}
