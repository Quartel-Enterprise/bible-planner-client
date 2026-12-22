package com.quare.bibleplanner.core.legal.data.repository

import com.quare.bibleplanner.core.legal.data.datasource.LegalLocalDataSource
import com.quare.bibleplanner.core.legal.data.datasource.LegalRemoteDataSource
import com.quare.bibleplanner.core.legal.data.dto.SavedLegalTextDto
import com.quare.bibleplanner.core.legal.data.mapper.LegalLanguageMapper
import com.quare.bibleplanner.core.legal.data.model.LegalRemoteAnswer
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey
import com.quare.bibleplanner.core.legal.data.parser.LegalDocumentParserImpl
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class LegalRepositoryImplTest {
    private val underADay = 23.hours + 59.minutes
    private val overADay = 24.hours + 1.minutes
    private val englishPrivacy = LegalTextKey(
        page = LegalPage.PRIVACY_POLICY,
        languageCode = "en",
    )
    private val spanishPrivacy = englishPrivacy.copy(languageCode = "es")
    private val englishTerms = englishPrivacy.copy(page = LegalPage.TERMS_OF_SERVICE)
    private var now = 1_766_000_000_000L
    private lateinit var repository: LegalRepositoryImpl
    private lateinit var local: FakeLegalLocalDataSource
    private lateinit var site: FakeLegalSite

    @Test
    fun `GIVEN a device that saved nothing WHEN observing a page THEN emits null`() = runTest {
        // Given
        prepareScenario()

        // When
        val title = observedTitle()

        // Then
        assertNull(title)
    }

    @Test
    fun `GIVEN a saved text and no network WHEN observing the page THEN emits it without asking the site`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Saved", age = overADay)),
            isOffline = true,
        )

        // When
        val title = observedTitle()

        // Then
        assertEquals("Saved", title)
        assertEquals(emptyList(), site.requestedKeys)
    }

    @Test
    fun `GIVEN a saved text that can not be read WHEN observing the page THEN emits null`() = runTest {
        // Given
        prepareScenario(saved = mapOf(englishPrivacy to savedAnswer(HTML_PAGE, age = Duration.ZERO)))

        // When
        val title = observedTitle()

        // Then
        assertNull(title)
    }

    @Test
    fun `GIVEN nothing saved WHEN refreshing THEN downloads and saves the text`() = runTest {
        // Given
        prepareScenario(published = mapOf(englishPrivacy to markdown("Privacy")))

        // When
        val result = refresh()

        // Then
        assertTrue(result.isSuccess)
        assertEquals("Privacy", observedTitle())
        assertEquals(listOf<String?>(null), site.requestedEtags)
    }

    @Test
    fun `GIVEN an open page WHEN a newer text is downloaded THEN shows the saved one and then the newer one`() =
        runTest {
            // Given
            prepareScenario(
                saved = mapOf(englishPrivacy to savedText("Old", age = overADay)),
                published = mapOf(englishPrivacy to markdown("New")),
            )
            val titles = mutableListOf<String?>()
            backgroundScope.launch {
                repository
                    .observeDocument(
                        page = LegalPage.PRIVACY_POLICY,
                        language = Language.ENGLISH,
                    ).collect { titles += it?.title }
            }
            runCurrent()

            // When
            refresh()
            runCurrent()

            // Then
            assertEquals(listOf<String?>("Old", "New"), titles)
        }

    @Test
    fun `GIVEN a text checked less than a day ago WHEN refreshing THEN does not ask the site`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Saved", age = underADay)),
            published = mapOf(englishPrivacy to markdown("New")),
        )

        // When
        val result = refresh()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(emptyList(), site.requestedKeys)
        assertEquals("Saved", observedTitle())
    }

    @Test
    fun `GIVEN a text checked over a day ago WHEN refreshing THEN asks with its ETag and takes the new text`() =
        runTest {
            // Given
            val saved = savedText("Old", age = overADay)
            prepareScenario(
                saved = mapOf(englishPrivacy to saved),
                published = mapOf(englishPrivacy to markdown("New")),
            )

            // When
            refresh()

            // Then
            assertEquals(listOf(saved.etag), site.requestedEtags)
            assertEquals("New", observedTitle())
        }

    @Test
    fun `GIVEN a new text was downloaded WHEN refreshing a day later THEN asks with the ETag of the new one`() =
        runTest {
            // Given
            prepareScenario(
                saved = mapOf(englishPrivacy to savedText("Old", age = overADay)),
                published = mapOf(englishPrivacy to markdown("New")),
            )
            refresh()
            now += overADay.inWholeMilliseconds

            // When
            refresh()

            // Then
            assertEquals(etagOf(markdown("New")), site.requestedEtags.last())
        }

    @Test
    fun `GIVEN a text the site did not change WHEN refreshing THEN keeps it`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Same", age = overADay)),
            published = mapOf(englishPrivacy to markdown("Same")),
        )

        // When
        val result = refresh()

        // Then
        assertTrue(result.isSuccess)
        assertEquals("Same", observedTitle())
        assertEquals(1, site.unchangedAnswers)
    }

    @Test
    fun `GIVEN the site just said the text did not change WHEN refreshing again THEN does not ask the site`() =
        runTest {
            // Given
            prepareScenario(
                saved = mapOf(englishPrivacy to savedText("Same", age = overADay)),
                published = mapOf(englishPrivacy to markdown("Same")),
            )
            refresh()

            // When
            refresh()

            // Then
            assertEquals(1, site.requestedKeys.size)
        }

    @Test
    fun `GIVEN no network and a saved text WHEN refreshing THEN keeps the saved one`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Saved", age = overADay)),
            isOffline = true,
        )

        // When
        refresh()

        // Then
        assertEquals("Saved", observedTitle())
    }

    @Test
    fun `GIVEN a failed download WHEN refreshing again THEN asks the site again`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Old", age = overADay)),
            published = mapOf(englishPrivacy to markdown("New")),
            isOffline = true,
        )
        refresh()
        site.isOffline = false

        // When
        refresh()

        // Then
        assertEquals("New", observedTitle())
    }

    @Test
    fun `GIVEN no network and nothing saved WHEN refreshing THEN reports the failure`() = runTest {
        // Given
        prepareScenario(isOffline = true)

        // When
        val result = refresh()

        // Then
        assertEquals("offline", result.exceptionOrNull()?.message)
        assertNull(observedTitle())
    }

    @Test
    fun `GIVEN an answer that can not be read WHEN refreshing a saved text THEN keeps the saved one`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Saved", age = overADay)),
            published = mapOf(englishPrivacy to HTML_PAGE),
        )

        // When
        refresh()

        // Then
        assertEquals("Saved", observedTitle())
    }

    @Test
    fun `GIVEN an answer that could not be read WHEN refreshing again THEN asks the site again`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Old", age = overADay)),
            published = mapOf(englishPrivacy to HTML_PAGE),
        )
        refresh()
        site.published = mapOf(englishPrivacy to markdown("New"))

        // When
        refresh()

        // Then
        assertEquals("New", observedTitle())
    }

    @Test
    fun `GIVEN an answer that can not be read and nothing saved WHEN refreshing THEN reports the failure`() = runTest {
        // Given
        prepareScenario(published = mapOf(englishPrivacy to ""))

        // When
        val result = refresh()

        // Then
        assertTrue(result.isFailure)
        assertNull(observedTitle())
    }

    @Test
    fun `GIVEN a saved spanish text WHEN its new answer can not be read THEN keeps the spanish one`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(spanishPrivacy to savedSpanishText()),
            published = mapOf(
                spanishPrivacy to HTML_PAGE,
                englishPrivacy to markdown("Privacy"),
            ),
        )

        // When
        refresh(language = Language.SPANISH)

        // Then
        assertEquals("Privacidad", observedTitle(language = Language.SPANISH))
    }

    @Test
    fun `GIVEN a fresh saved text that can not be read WHEN refreshing THEN downloads it whole again`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedAnswer(HTML_PAGE, age = Duration.ZERO)),
            published = mapOf(englishPrivacy to markdown("Privacy")),
        )

        // When
        refresh()

        // Then
        assertEquals("Privacy", observedTitle())
        assertEquals(listOf<String?>(null), site.requestedEtags)
    }

    @Test
    fun `GIVEN a language the site does not have WHEN refreshing THEN shows the english text in it`() = runTest {
        // Given
        prepareScenario(published = mapOf(englishPrivacy to markdown("Privacy")))

        // When
        val result = refresh(language = Language.SPANISH)

        // Then
        assertTrue(result.isSuccess)
        assertEquals("Privacy", observedTitle(language = Language.SPANISH))
    }

    @Test
    fun `GIVEN the english text stands for a language WHEN refreshing the same day THEN does not ask the site`() =
        runTest {
            // Given
            prepareScenario(published = mapOf(englishPrivacy to markdown("Privacy")))
            refresh(language = Language.SPANISH)
            val requestsBefore = site.requestedKeys.size

            // When
            refresh(language = Language.SPANISH)

            // Then
            assertEquals(requestsBefore, site.requestedKeys.size)
        }

    @Test
    fun `GIVEN the english text stands for a language WHEN it did not change a day later THEN keeps it`() = runTest {
        // Given
        prepareScenario(published = mapOf(englishPrivacy to markdown("Privacy")))
        refresh(language = Language.SPANISH)
        now += overADay.inWholeMilliseconds

        // When
        val result = refresh(language = Language.SPANISH)

        // Then
        assertTrue(result.isSuccess)
        assertEquals("Privacy", observedTitle(language = Language.SPANISH))
        assertEquals(1, site.unchangedAnswers)
    }

    @Test
    fun `GIVEN the english text stands for a language answered with a page WHEN english changes THEN shows it`() =
        runTest {
            // Given
            prepareScenario(
                published = mapOf(
                    spanishPrivacy to HTML_PAGE,
                    englishPrivacy to markdown("Old"),
                ),
            )
            refresh(language = Language.SPANISH)
            now += overADay.inWholeMilliseconds
            site.published += englishPrivacy to markdown("New")

            // When
            val result = refresh(language = Language.SPANISH)

            // Then
            assertTrue(result.isSuccess)
            assertEquals("New", observedTitle(language = Language.SPANISH))
        }

    @Test
    fun `GIVEN the english text stands for a language WHEN the site gets the language THEN shows it`() = runTest {
        // Given
        prepareScenario(published = mapOf(englishPrivacy to markdown("Privacy")))
        refresh(language = Language.SPANISH)
        now += overADay.inWholeMilliseconds
        site.published += spanishPrivacy to markdown("Privacidad")

        // When
        refresh(language = Language.SPANISH)

        // Then
        assertEquals("Privacidad", observedTitle(language = Language.SPANISH))
    }

    @Test
    fun `GIVEN a site without the language or english WHEN refreshing THEN reports the failure`() = runTest {
        // Given
        prepareScenario(published = emptyMap())

        // When
        val result = refresh(language = Language.SPANISH)

        // Then
        assertTrue(result.isFailure)
        assertNull(observedTitle(language = Language.SPANISH))
        assertEquals(listOf(spanishPrivacy, englishPrivacy), site.requestedKeys)
    }

    @Test
    fun `GIVEN english itself is missing WHEN refreshing it THEN reports the failure after asking once`() = runTest {
        // Given
        prepareScenario(published = emptyMap())

        // When
        val result = refresh()

        // Then
        assertTrue(result.isFailure)
        assertEquals(listOf(englishPrivacy), site.requestedKeys)
    }

    @Test
    fun `GIVEN a saved text WHEN the site has neither its language nor english THEN keeps the saved one`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(spanishPrivacy to savedSpanishText()),
            published = emptyMap(),
        )

        // When
        refresh(language = Language.SPANISH)

        // Then
        assertEquals("Privacidad", observedTitle(language = Language.SPANISH))
    }

    @Test
    fun `GIVEN nothing saved WHEN refreshing the same text twice at once THEN downloads it once`() = runTest {
        // Given
        prepareScenario(published = mapOf(englishPrivacy to markdown("Privacy")))

        // When
        val results = listOf(
            async { refresh() },
            async { refresh() },
        ).awaitAll()

        // Then
        assertTrue(results.all { it.isSuccess })
        assertEquals(listOf(englishPrivacy), site.requestedKeys)
    }

    @Test
    fun `GIVEN nothing saved WHEN refreshing both pages at once THEN neither waits for the other`() = runTest {
        // Given
        prepareScenario(
            published = mapOf(
                englishPrivacy to markdown("Privacy"),
                englishTerms to markdown("Terms"),
            ),
        )

        // When
        listOf(
            async { refresh() },
            async { refresh(page = LegalPage.TERMS_OF_SERVICE) },
        ).awaitAll()

        // Then
        assertEquals(site.latency.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN one page just checked WHEN refreshing another page or language THEN still asks for it`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Privacy", age = Duration.ZERO)),
            published = mapOf(
                spanishPrivacy to markdown("Privacidad"),
                englishTerms to markdown("Terms"),
            ),
        )

        // When
        refresh(language = Language.SPANISH)
        refresh(page = LegalPage.TERMS_OF_SERVICE)

        // Then
        assertEquals(listOf(spanishPrivacy, englishTerms), site.requestedKeys)
        assertEquals("Privacy", observedTitle())
        assertEquals("Privacidad", observedTitle(language = Language.SPANISH))
        assertEquals("Terms", observedTitle(page = LegalPage.TERMS_OF_SERVICE))
    }

    @Test
    fun `GIVEN a clock set back since the last check WHEN refreshing THEN asks the site`() = runTest {
        // Given
        prepareScenario(
            saved = mapOf(englishPrivacy to savedText("Old", age = -overADay)),
            published = mapOf(englishPrivacy to markdown("New")),
        )

        // When
        refresh()

        // Then
        assertEquals("New", observedTitle())
    }

    private suspend fun refresh(
        page: LegalPage = LegalPage.PRIVACY_POLICY,
        language: Language = Language.ENGLISH,
    ): Result<Unit> = repository.refreshDocument(
        page = page,
        language = language,
    )

    private suspend fun observedTitle(
        page: LegalPage = LegalPage.PRIVACY_POLICY,
        language: Language = Language.ENGLISH,
    ): String? = repository
        .observeDocument(
            page = page,
            language = language,
        ).first()
        ?.title

    private fun savedText(
        title: String,
        age: Duration,
        languageCode: String = "en",
    ): SavedLegalTextDto = savedAnswer(
        content = markdown(title),
        age = age,
        languageCode = languageCode,
    )

    private fun savedSpanishText(): SavedLegalTextDto = savedText(
        title = "Privacidad",
        age = overADay,
        languageCode = "es",
    )

    private fun savedAnswer(
        content: String,
        age: Duration,
        languageCode: String = "en",
    ): SavedLegalTextDto = SavedLegalTextDto(
        markdown = content,
        languageCode = languageCode,
        etag = etagOf(content),
        checkedAt = now - age.inWholeMilliseconds,
    )

    private fun markdown(title: String): String = "---\ntitle: $title\nupdated: 2026-12-18\n---\n\nA paragraph.\n"

    private fun TestScope.prepareScenario(
        saved: Map<LegalTextKey, SavedLegalTextDto> = emptyMap(),
        published: Map<LegalTextKey, String> = emptyMap(),
        isOffline: Boolean = false,
    ) {
        local = FakeLegalLocalDataSource(saved)
        site = FakeLegalSite(
            published = published,
            isOffline = isOffline,
        )
        repository = LegalRepositoryImpl(
            local = local,
            remote = site,
            parser = LegalDocumentParserImpl(),
            languageMapper = LegalLanguageMapper(),
            currentTimestampProvider = { now },
            dispatcher = UnconfinedTestDispatcher(testScheduler),
        )
    }

    private companion object {
        const val HTML_PAGE = "<!DOCTYPE html><html><head><title>Bible Planner</title></head><body></body></html>"
    }
}

private fun etagOf(content: String): String = "\"${content.hashCode()}\""

private class FakeLegalLocalDataSource(
    saved: Map<LegalTextKey, SavedLegalTextDto>,
) : LegalLocalDataSource {
    private val texts = MutableStateFlow(saved)

    override fun observeText(key: LegalTextKey): Flow<SavedLegalTextDto?> = texts.map { it[key] }

    override suspend fun getText(key: LegalTextKey): SavedLegalTextDto? = texts.value[key]

    override suspend fun saveText(
        key: LegalTextKey,
        text: SavedLegalTextDto,
    ) {
        texts.update { it + (key to text) }
    }
}

// Answers as the site does: 304 to the ETag of the text it publishes, 404 for one it doesn't have.
private class FakeLegalSite(
    var published: Map<LegalTextKey, String>,
    var isOffline: Boolean,
) : LegalRemoteDataSource {
    val latency = 1.seconds
    val requestedKeys = mutableListOf<LegalTextKey>()
    val requestedEtags = mutableListOf<String?>()
    var unchangedAnswers = 0
        private set

    override suspend fun fetchMarkdown(
        key: LegalTextKey,
        etag: String?,
    ): LegalRemoteAnswer {
        requestedKeys += key
        requestedEtags += etag
        delay(latency)
        if (isOffline) error("offline")
        val content = published[key] ?: return LegalRemoteAnswer.Missing
        if (etag == etagOf(content)) {
            unchangedAnswers++
            return LegalRemoteAnswer.Unchanged
        }
        return LegalRemoteAnswer.Text(
            markdown = content,
            etag = etagOf(content),
        )
    }
}
