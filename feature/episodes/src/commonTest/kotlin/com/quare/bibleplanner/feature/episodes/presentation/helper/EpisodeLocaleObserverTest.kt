package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeLocaleObserverTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val englishNames = mapOf(BookId.GEN to "Genesis")
    private val portugueseNames = mapOf(BookId.GEN to "Genesis em portugues")
    private lateinit var appLanguage: MutableSharedFlow<Language>
    private lateinit var emissions: MutableList<EpisodeLocaleModel>
    private lateinit var loadedLanguages: MutableList<Language>

    @Test
    fun `GIVEN the app language WHEN observing THEN emits it with the book names`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadedNames = listOf(englishNames))

        // When
        appLanguage.emit(Language.ENGLISH)

        // Then
        assertEquals(
            listOf(
                EpisodeLocaleModel(
                    language = Language.ENGLISH,
                    bookNames = englishNames,
                ),
            ),
            emissions,
        )
    }

    @Test
    fun `GIVEN an observed language WHEN the app language changes THEN reloads the book names in it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadedNames = listOf(englishNames, portugueseNames))
            appLanguage.emit(Language.ENGLISH)

            // When
            appLanguage.emit(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(
                EpisodeLocaleModel(
                    language = Language.PORTUGUESE_BRAZIL,
                    bookNames = portugueseNames,
                ),
                emissions.last(),
            )
            assertEquals(listOf(Language.ENGLISH, Language.PORTUGUESE_BRAZIL), loadedLanguages)
        }

    @Test
    fun `GIVEN an observed language WHEN the same language is emitted again THEN does not reload the names`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadedNames = listOf(englishNames))
            appLanguage.emit(Language.ENGLISH)

            // When
            appLanguage.emit(Language.ENGLISH)

            // Then
            assertEquals(1, emissions.size)
            assertEquals(listOf(Language.ENGLISH), loadedLanguages)
        }

    private fun TestScope.prepareScenario(loadedNames: List<Map<BookId, String>>) {
        appLanguage = MutableSharedFlow()
        emissions = mutableListOf()
        loadedLanguages = mutableListOf()
        val observer = EpisodeLocaleObserver(
            getAppLanguageFlow = { appLanguage },
            loadEpisodeBookNames = { language ->
                loadedLanguages += language
                loadedNames[loadedLanguages.lastIndex]
            },
        )
        backgroundScope.launch { observer.observeLocale().collect { locale -> emissions += locale } }
    }
}
