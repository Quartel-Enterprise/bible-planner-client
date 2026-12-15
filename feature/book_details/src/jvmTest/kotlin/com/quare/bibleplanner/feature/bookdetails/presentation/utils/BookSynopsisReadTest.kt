package com.quare.bibleplanner.feature.bookdetails.presentation.utils

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

internal class BookSynopsisReadTest {
    private val originalLocale: Locale = Locale.getDefault()
    private lateinit var composeSynopses: Map<BookId, String>

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN an en-US app locale WHEN reading every synopsis THEN matches the English Compose synopses`() = runTest {
        // Given
        prepareScenario(
            resourceLanguageTag = "en-US",
            appLanguageTag = "en-US",
        )

        // When
        val synopses = readEverySynopsis()

        // Then
        assertEquals(composeSynopses, synopses)
    }

    @Test
    fun `GIVEN a pt-BR app locale WHEN reading every synopsis THEN matches the Portuguese Compose synopses`() =
        runTest {
            // Given
            prepareScenario(
                resourceLanguageTag = "pt-BR",
                appLanguageTag = "pt-BR",
            )

            // When
            val synopses = readEverySynopsis()

            // Then
            assertEquals(composeSynopses, synopses)
        }

    @Test
    fun `GIVEN an es-ES app locale WHEN reading every synopsis THEN matches the Spanish Compose synopses`() = runTest {
        // Given
        prepareScenario(
            resourceLanguageTag = "es-ES",
            appLanguageTag = "es-ES",
        )

        // When
        val synopses = readEverySynopsis()

        // Then
        assertEquals(composeSynopses, synopses)
    }

    @Test
    fun `GIVEN an es-MX app locale WHEN reading every synopsis THEN returns the Spanish synopses`() = runTest {
        // Given
        prepareScenario(
            resourceLanguageTag = "es",
            appLanguageTag = "es-MX",
        )

        // When
        val synopses = readEverySynopsis()

        // Then
        assertEquals(composeSynopses, synopses)
    }

    @Test
    fun `GIVEN a fr-FR app locale WHEN reading every synopsis THEN falls back to the English synopses`() = runTest {
        // Given
        prepareScenario(
            resourceLanguageTag = "en",
            appLanguageTag = "fr-FR",
        )

        // When
        val synopses = readEverySynopsis()

        // Then
        assertEquals(composeSynopses, synopses)
    }

    @Test
    fun `GIVEN a pt-PT app locale WHEN reading every synopsis THEN falls back to the English synopses`() = runTest {
        // Given
        prepareScenario(
            resourceLanguageTag = "en",
            appLanguageTag = "pt-PT",
        )

        // When
        val synopses = readEverySynopsis()

        // Then
        assertEquals(composeSynopses, synopses)
    }

    @Test
    fun `GIVEN each supported app locale WHEN reading every synopsis THEN no two books share a synopsis`() = runTest {
        // Given
        val languageTags = listOf("en", "pt-BR", "es")

        // When
        val distinctCounts = languageTags.map { languageTag ->
            Locale.setDefault(Locale.forLanguageTag(languageTag))
            readEverySynopsis().values.toSet().size
        }

        // Then
        assertEquals(List(languageTags.size) { BookId.entries.size }, distinctCounts)
    }

    @Test
    fun `GIVEN every book WHEN reading it in English Portuguese and Spanish THEN each language has its own text`() =
        runTest {
            // Given
            val languageTags = listOf("en", "pt-BR", "es")

            // When
            val synopsesByLanguage = languageTags.map { languageTag ->
                Locale.setDefault(Locale.forLanguageTag(languageTag))
                readEverySynopsis()
            }

            // Then
            val booksWithARepeatedText = BookId.entries.filter { book ->
                synopsesByLanguage.map { it.getValue(book) }.toSet().size != languageTags.size
            }
            assertEquals(emptyList(), booksWithARepeatedText)
        }

    @Test
    fun `GIVEN a synopsis read in pt-BR WHEN switching the app locale to Spanish THEN reads the Spanish synopsis`() =
        runTest {
            // Given
            prepareScenario(
                resourceLanguageTag = "es",
                appLanguageTag = "pt-BR",
            )
            val portugueseSynopsis = BookId.GEN.readSynopsis()
            Locale.setDefault(Locale.forLanguageTag("es"))

            // When
            val synopsis = BookId.GEN.readSynopsis()

            // Then
            assertNotEquals(portugueseSynopsis, synopsis)
            assertEquals(composeSynopses.getValue(BookId.GEN), synopsis)
        }

    @Test
    fun `GIVEN an English app locale WHEN reading every synopsis in Spanish THEN matches the Spanish synopses`() =
        runTest {
            // Given
            prepareScenario(
                resourceLanguageTag = "es",
                appLanguageTag = "en-US",
            )

            // When
            val synopses = BookId.entries.associateWith { book -> book.readSynopsis(Language.SPANISH) }

            // Then
            assertEquals(composeSynopses, synopses)
        }

    private suspend fun prepareScenario(
        resourceLanguageTag: String,
        appLanguageTag: String,
    ) {
        Locale.setDefault(Locale.forLanguageTag(resourceLanguageTag))
        composeSynopses = BookId.entries.associateWith { book -> getString(book.toSynopsisResource()) }
        Locale.setDefault(Locale.forLanguageTag(appLanguageTag))
    }
}

private fun readEverySynopsis(): Map<BookId, String> = BookId.entries.associateWith(BookId::readSynopsis)
