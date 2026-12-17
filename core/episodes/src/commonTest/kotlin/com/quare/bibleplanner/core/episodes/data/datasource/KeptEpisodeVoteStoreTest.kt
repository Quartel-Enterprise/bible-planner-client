package com.quare.bibleplanner.core.episodes.data.datasource

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.episodes.data.model.KeptEpisodeVoteModel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class KeptEpisodeVoteStoreTest {
    private val like = KeptEpisodeVoteModel(
        book = "genesis",
        episode = 2,
        vote = "like",
        languageTag = "pt-BR",
        tappedAtMillis = 1_000L,
    )
    private lateinit var store: KeptEpisodeVoteStore

    @BeforeTest
    fun setUp() {
        store = KeptEpisodeVoteStore(FakePreferencesDataStore(emptyPreferences()))
    }

    @Test
    fun `GIVEN a kept vote WHEN taking it THEN returns the vote as kept`() = runTest {
        // Given
        store.keep(like)

        // When
        val taken = store.takeOrNull()

        // Then
        assertEquals(like, taken)
    }

    @Test
    fun `GIVEN a kept cleared vote WHEN taking it THEN returns it with a null vote`() = runTest {
        // Given
        val cleared = like.copy(vote = null)
        store.keep(cleared)

        // When
        val taken = store.takeOrNull()

        // Then
        assertEquals(cleared, taken)
    }

    @Test
    fun `GIVEN a kept vote already taken WHEN taking it again THEN returns null`() = runTest {
        // Given
        store.keep(like)
        store.takeOrNull()

        // When
        val taken = store.takeOrNull()

        // Then
        assertNull(taken)
    }

    @Test
    fun `GIVEN nothing kept WHEN taking the vote THEN returns null`() = runTest {
        // When
        val taken = store.takeOrNull()

        // Then
        assertNull(taken)
    }

    @Test
    fun `GIVEN a kept like WHEN keeping a cleared vote of another episode THEN taking returns only the later one`() =
        runTest {
            // Given
            store.keep(like)
            val later = KeptEpisodeVoteModel(
                book = "exodus",
                episode = 0,
                vote = null,
                languageTag = "es",
                tappedAtMillis = 2_000L,
            )

            // When
            store.keep(later)

            // Then
            assertEquals(later, store.takeOrNull())
            assertNull(store.takeOrNull())
        }
}
