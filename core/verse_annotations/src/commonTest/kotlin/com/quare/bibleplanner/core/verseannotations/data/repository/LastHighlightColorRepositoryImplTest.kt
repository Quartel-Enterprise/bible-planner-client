package com.quare.bibleplanner.core.verseannotations.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class LastHighlightColorRepositoryImplTest {
    private val customColor = HighlightColor.Custom(
        hue = 265,
        saturation = 45,
        lightness = 62,
    )
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: LastHighlightColorRepositoryImpl

    @Test
    fun `GIVEN no color ever used WHEN loading THEN there is none`() = runTest {
        // Given
        prepareScenario()

        // When
        val color = repository.loadColor()

        // Then
        assertNull(color)
    }

    @Test
    fun `GIVEN a saved preset WHEN the app reopens and loads THEN returns that preset`() = runTest {
        // Given
        prepareScenario()
        repository.saveColor(PhraseFixture.green)

        // When
        val color = LastHighlightColorRepositoryImpl(dataStore).loadColor()

        // Then
        assertEquals(
            expected = PhraseFixture.green,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a saved custom mix WHEN the app reopens and loads THEN returns the same mix`() = runTest {
        // Given
        prepareScenario()
        repository.saveColor(customColor)

        // When
        val color = LastHighlightColorRepositoryImpl(dataStore).loadColor()

        // Then
        assertEquals(
            expected = customColor,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a color already saved WHEN saving another THEN loads the last one`() = runTest {
        // Given
        prepareScenario()
        repository.saveColor(PhraseFixture.green)

        // When
        repository.saveColor(customColor)

        // Then
        assertEquals(
            expected = customColor,
            actual = repository.loadColor(),
        )
    }

    @Test
    fun `GIVEN an unreadable stored value WHEN loading THEN there is none`() = runTest {
        // Given
        prepareScenario(storedValue = "not-a-color")

        // When
        val color = repository.loadColor()

        // Then
        assertNull(color)
    }

    private fun prepareScenario(storedValue: String? = null) {
        val lastColorKey = stringPreferencesKey("last_highlight_color")
        dataStore = FakePreferencesDataStore(
            initial = storedValue?.let { value -> preferencesOf(lastColorKey to value) } ?: preferencesOf(),
        )
        repository = LastHighlightColorRepositoryImpl(dataStore)
    }
}
