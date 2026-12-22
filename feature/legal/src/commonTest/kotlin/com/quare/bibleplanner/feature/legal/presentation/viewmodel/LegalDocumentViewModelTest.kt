package com.quare.bibleplanner.feature.legal.presentation.viewmodel

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.legal.domain.model.LegalBlock
import com.quare.bibleplanner.core.legal.domain.model.LegalDate
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.core.legal.domain.model.LegalSpan
import com.quare.bibleplanner.core.legal.domain.model.LegalText
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiAction
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiEvent
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class LegalDocumentViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val privacyRoute = LegalDocumentNavRoute(
        page = LegalPage.PRIVACY_POLICY,
        anchor = null,
    )
    private val termsRoute = LegalDocumentNavRoute(
        page = LegalPage.TERMS_OF_SERVICE,
        anchor = null,
    )

    // The security section is the block 1 of the saved text and the block 3 of the newer one.
    private val savedText = createDocument(
        title = "Privacy Policy",
        blocks = listOf(createParagraph("Intro"), createSection(SECURITY_ANCHOR)),
    )
    private val newerText = createDocument(
        title = "Privacy Policy, revised",
        blocks = listOf(
            createParagraph("Intro"),
            createSection("data"),
            createParagraph("What we keep"),
            createSection(SECURITY_ANCHOR),
        ),
    )
    private val spanishText = createDocument(
        title = "Política de privacidad",
        blocks = listOf(createParagraph("Introducción")),
    )

    private lateinit var viewModel: LegalDocumentViewModel
    private lateinit var backStack: AppBackStack
    private lateinit var appLanguage: MutableSharedFlow<Language>
    private lateinit var savedTexts: MutableStateFlow<Map<Pair<LegalPage, Language>, LegalDocument>>
    private lateinit var download: suspend () -> Result<Unit>
    private lateinit var downloads: List<Pair<LegalPage, Language>>
    private lateinit var actions: List<LegalDocumentUiAction>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a saved text WHEN opening while a newer one downloads THEN shows the saved text`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = LegalDocumentUiState(
                    page = LegalPage.PRIVACY_POLICY,
                    document = savedText,
                    hasLoadFailed = false,
                    focusedBlockIndex = null,
                ),
                actual = state,
            )
            assertEquals(
                expected = listOf(LegalPage.PRIVACY_POLICY to Language.ENGLISH),
                actual = downloads,
            )
        }

    @Test
    fun `GIVEN a saved text on screen WHEN a newer one is downloaded THEN it takes its place`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            save(newerText)

            // Then
            assertEquals(
                expected = newerText,
                actual = viewModel.uiState.value.document,
            )
        }

    @Test
    fun `GIVEN a saved text WHEN the download fails THEN keeps the text and shows no error`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                savedText = savedText,
                initialDownload = ::failToDownload,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = savedText,
                actual = state.document,
            )
            assertFalse(state.showsLoadFailed)
            assertFalse(state.showsSkeleton)
        }

    @Test
    fun `GIVEN a saved text still being read WHEN the download fails at once THEN never shows the error`() =
        runTest(testDispatcher) {
            // Given
            val reading = CompletableDeferred<Unit>()
            prepareScenario(
                savedText = savedText,
                awaitRead = reading::await,
                initialDownload = ::failToDownload,
            )
            val states = mutableListOf<LegalDocumentUiState>()
            backgroundScope.launch { viewModel.uiState.collect { states += it } }

            // When
            reading.complete(Unit)

            // Then
            assertTrue(states.none(LegalDocumentUiState::showsLoadFailed))
            assertEquals(
                expected = savedText,
                actual = states.last().document,
            )
        }

    @Test
    fun `GIVEN nothing saved WHEN opening while the text downloads THEN shows the skeleton`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = LegalPage.PRIVACY_POLICY,
                actual = state.page,
            )
            assertTrue(state.showsSkeleton)
            assertFalse(state.showsLoadFailed)
        }

    @Test
    fun `GIVEN the skeleton WHEN the text is downloaded THEN shows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        save(savedText)

        // Then
        assertEquals(
            expected = savedText,
            actual = viewModel.uiState.value.document,
        )
        assertFalse(viewModel.uiState.value.showsSkeleton)
    }

    @Test
    fun `GIVEN the skeleton WHEN the download fails THEN shows the error`() = runTest(testDispatcher) {
        // Given
        val answer = CompletableDeferred<Result<Unit>>()
        prepareScenario(initialDownload = answer::await)

        // When
        answer.complete(failToDownload())

        // Then
        assertTrue(viewModel.uiState.value.showsLoadFailed)
        assertFalse(viewModel.uiState.value.showsSkeleton)
    }

    @Test
    fun `GIVEN the error WHEN trying again THEN shows the skeleton and tracks it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(initialDownload = ::failToDownload)
        download = ::awaitCancellation

        // When
        viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

        // Then
        assertTrue(viewModel.uiState.value.showsSkeleton)
        assertEquals(
            expected = listOf("legal_document_retry_clicked" to mapOf<String, Any>("page" to "privacy")),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a retry still loading WHEN trying again twice more THEN downloads and tracks once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialDownload = ::failToDownload)
            download = ::awaitCancellation
            viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

            // When
            repeat(2) { viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked) }

            // Then
            assertEquals(
                expected = List(2) { LegalPage.PRIVACY_POLICY to Language.ENGLISH },
                actual = downloads,
            )
            assertEquals(
                expected = 1,
                actual = trackedEvents.size,
            )
        }

    @Test
    fun `GIVEN the error WHEN trying again downloads the text THEN shows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(initialDownload = ::failToDownload)
        download = {
            save(savedText)
            Result.success(Unit)
        }

        // When
        viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

        // Then
        assertEquals(
            expected = savedText,
            actual = viewModel.uiState.value.document,
        )
        assertFalse(viewModel.uiState.value.showsLoadFailed)
    }

    @Test
    fun `GIVEN the error WHEN trying again fails too THEN shows the error again`() = runTest(testDispatcher) {
        // Given
        prepareScenario(initialDownload = ::failToDownload)

        // When
        viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

        // Then
        assertTrue(viewModel.uiState.value.showsLoadFailed)
    }

    @Test
    fun `GIVEN a retry that failed WHEN trying again THEN downloads once more`() = runTest(testDispatcher) {
        // Given
        prepareScenario(initialDownload = ::failToDownload)
        viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

        // When
        viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

        // Then
        assertEquals(
            expected = 3,
            actual = downloads.size,
        )
    }

    @Test
    fun `GIVEN the skeleton of the first download WHEN trying again THEN ignores it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

        // Then
        assertEquals(
            expected = 1,
            actual = downloads.size,
        )
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a saved text whose download failed WHEN trying again THEN ignores it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            savedText = savedText,
            initialDownload = ::failToDownload,
        )

        // When
        viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

        // Then
        assertEquals(
            expected = 1,
            actual = downloads.size,
        )
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an open text WHEN the app language changes THEN shows and refreshes the text in that language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)
            save(
                document = spanishText,
                language = Language.SPANISH,
            )

            // When
            appLanguage.emit(Language.SPANISH)

            // Then
            assertEquals(
                expected = spanishText,
                actual = viewModel.uiState.value.document,
            )
            assertEquals(
                expected = LegalPage.PRIVACY_POLICY to Language.SPANISH,
                actual = downloads.last(),
            )
        }

    @Test
    fun `GIVEN an open text WHEN the app changes to a language with nothing saved THEN shows the skeleton`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            appLanguage.emit(Language.SPANISH)

            // Then
            assertTrue(viewModel.uiState.value.showsSkeleton)
        }

    @Test
    fun `GIVEN the error WHEN the app language changes THEN shows the skeleton while the new text downloads`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialDownload = ::failToDownload)
            download = ::awaitCancellation

            // When
            appLanguage.emit(Language.SPANISH)

            // Then
            assertTrue(viewModel.uiState.value.showsSkeleton)
        }

    @Test
    fun `GIVEN the error WHEN the text of a new app language is still being read THEN shows the skeleton`() =
        runTest(testDispatcher) {
            // Given
            var reading = CompletableDeferred(Unit)
            prepareScenario(
                awaitRead = { reading.await() },
                initialDownload = ::failToDownload,
            )
            reading = CompletableDeferred()

            // When
            appLanguage.emit(Language.SPANISH)

            // Then
            assertTrue(viewModel.uiState.value.showsSkeleton)
        }

    @Test
    fun `GIVEN the language changed WHEN the text of the previous one is saved THEN keeps the current text`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)
            save(
                document = spanishText,
                language = Language.SPANISH,
            )
            appLanguage.emit(Language.SPANISH)

            // When
            save(newerText)

            // Then
            assertEquals(
                expected = spanishText,
                actual = viewModel.uiState.value.document,
            )
        }

    @Test
    fun `GIVEN the error in a language the app changed to WHEN trying again THEN downloads that language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                savedText = savedText,
                initialDownload = ::failToDownload,
            )
            appLanguage.emit(Language.SPANISH)

            // When
            viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)

            // Then
            assertEquals(
                expected = listOf(Language.ENGLISH, Language.SPANISH, Language.SPANISH),
                actual = downloads.map { (_, language) -> language },
            )
        }

    @Test
    fun `GIVEN a new language downloading WHEN the retry of the previous one fails THEN keeps the skeleton`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialDownload = ::failToDownload)
            val englishRetry = CompletableDeferred<Result<Unit>>()
            download = englishRetry::await
            viewModel.onEvent(LegalDocumentUiEvent.OnRetryClicked)
            download = ::awaitCancellation
            appLanguage.emit(Language.SPANISH)

            // When
            englishRetry.complete(failToDownload())

            // Then
            assertTrue(viewModel.uiState.value.showsSkeleton)
        }

    @Test
    fun `GIVEN an open text WHEN the same app language is emitted again THEN does not download again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            appLanguage.emit(Language.ENGLISH)

            // Then
            assertEquals(
                expected = 1,
                actual = downloads.size,
            )
        }

    @Test
    fun `GIVEN a route with an anchor WHEN opening THEN focuses the block of that section`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            route = privacyRoute.copy(anchor = SECURITY_ANCHOR),
            savedText = savedText,
        )

        // When
        val focusedBlockIndex = viewModel.uiState.value.focusedBlockIndex

        // Then
        assertEquals(
            expected = 1,
            actual = focusedBlockIndex,
        )
    }

    @Test
    fun `GIVEN a route with an unknown anchor WHEN opening THEN opens at the top`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            route = privacyRoute.copy(anchor = UNKNOWN_ANCHOR),
            savedText = savedText,
        )

        // When
        val focusedBlockIndex = viewModel.uiState.value.focusedBlockIndex

        // Then
        assertNull(focusedBlockIndex)
    }

    @Test
    fun `GIVEN a route with an anchor and nothing saved WHEN the text is downloaded THEN focuses the section`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(route = privacyRoute.copy(anchor = SECURITY_ANCHOR))

            // When
            save(savedText)

            // Then
            assertEquals(
                expected = 1,
                actual = viewModel.uiState.value.focusedBlockIndex,
            )
        }

    @Test
    fun `GIVEN a focused section WHEN a newer text holds it elsewhere THEN the index follows it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                route = privacyRoute.copy(anchor = SECURITY_ANCHOR),
                savedText = savedText,
            )

            // When
            save(newerText)

            // Then
            assertEquals(
                expected = 3,
                actual = viewModel.uiState.value.focusedBlockIndex,
            )
        }

    @Test
    fun `GIVEN the privacy policy WHEN tapping a link to one of its sections THEN scrolls to it and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            tapLink(LegalLink.Section(SECURITY_ANCHOR))

            // Then
            assertEquals(
                expected = listOf<LegalDocumentUiAction>(LegalDocumentUiAction.ScrollToSection(1)),
                actual = actions,
            )
            assertEquals(
                expected = listOf(
                    createLinkEvent(
                        page = "privacy",
                        target = "privacy",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the privacy policy WHEN tapping a link to a missing section THEN scrolls to the top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            tapLink(LegalLink.Section(UNKNOWN_ANCHOR))

            // Then
            assertEquals(
                expected = listOf<LegalDocumentUiAction>(LegalDocumentUiAction.ScrollToSection(null)),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN the privacy policy WHEN tapping a page link to its own section THEN scrolls without navigating`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            tapLink(
                LegalLink.Page(
                    page = LegalPage.PRIVACY_POLICY,
                    anchor = SECURITY_ANCHOR,
                ),
            )

            // Then
            assertEquals(
                expected = listOf<LegalDocumentUiAction>(LegalDocumentUiAction.ScrollToSection(1)),
                actual = actions,
            )
            assertEquals(
                expected = listOf(MainNavRoute, privacyRoute),
                actual = backStack.entries.value,
            )
            assertEquals(
                expected = listOf(
                    createLinkEvent(
                        page = "privacy",
                        target = "privacy",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the privacy policy WHEN tapping a page link to itself with no anchor THEN scrolls to the top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            tapLink(
                LegalLink.Page(
                    page = LegalPage.PRIVACY_POLICY,
                    anchor = null,
                ),
            )

            // Then
            assertEquals(
                expected = listOf<LegalDocumentUiAction>(LegalDocumentUiAction.ScrollToSection(null)),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN the privacy policy WHEN tapping a link to the terms THEN opens them over it at that section`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            tapLink(
                LegalLink.Page(
                    page = LegalPage.TERMS_OF_SERVICE,
                    anchor = SECURITY_ANCHOR,
                ),
            )

            // Then
            assertEquals(
                expected = listOf(MainNavRoute, privacyRoute, termsRoute.copy(anchor = SECURITY_ANCHOR)),
                actual = backStack.entries.value,
            )
            assertEquals(
                expected = listOf(
                    createLinkEvent(
                        page = "privacy",
                        target = "terms",
                    ),
                ),
                actual = trackedEvents,
            )
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the terms opened over the policy WHEN tapping a link to the policy THEN goes back to it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                route = termsRoute,
                routesBelow = listOf(MainNavRoute, privacyRoute),
            )

            // When
            tapLink(
                LegalLink.Page(
                    page = LegalPage.PRIVACY_POLICY,
                    anchor = null,
                ),
            )

            // Then
            assertEquals(
                expected = listOf(MainNavRoute, privacyRoute),
                actual = backStack.entries.value,
            )
            assertEquals(
                expected = listOf(
                    createLinkEvent(
                        page = "terms",
                        target = "privacy",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the terms over the policy WHEN tapping a link to a policy section THEN goes back to that section`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                route = termsRoute,
                routesBelow = listOf(MainNavRoute, privacyRoute),
            )

            // When
            tapLink(
                LegalLink.Page(
                    page = LegalPage.PRIVACY_POLICY,
                    anchor = SECURITY_ANCHOR,
                ),
            )

            // Then
            assertEquals(
                expected = listOf(MainNavRoute, privacyRoute.copy(anchor = SECURITY_ANCHOR)),
                actual = backStack.entries.value,
            )
        }

    @Test
    fun `GIVEN the terms over a policy section WHEN tapping a link to the policy THEN goes back to its top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                route = termsRoute,
                routesBelow = listOf(MainNavRoute, privacyRoute.copy(anchor = SECURITY_ANCHOR)),
            )

            // When
            tapLink(
                LegalLink.Page(
                    page = LegalPage.PRIVACY_POLICY,
                    anchor = null,
                ),
            )

            // Then
            assertEquals(
                expected = listOf(MainNavRoute, privacyRoute),
                actual = backStack.entries.value,
            )
        }

    @Test
    fun `GIVEN the privacy policy WHEN tapping an external link THEN opens it outside and tracks no address`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)

            // When
            tapLink(LegalLink.External(EXTERNAL_URL))

            // Then
            assertEquals(
                expected = listOf<LegalDocumentUiAction>(LegalDocumentUiAction.OpenUrl(EXTERNAL_URL)),
                actual = actions,
            )
            assertEquals(
                expected = listOf(
                    createLinkEvent(
                        page = "privacy",
                        target = "external",
                    ),
                ),
                actual = trackedEvents,
            )
            assertEquals(
                expected = listOf(MainNavRoute, privacyRoute),
                actual = backStack.entries.value,
            )
        }

    @Test
    fun `GIVEN the terms over the policy WHEN going back THEN shows the policy and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                route = termsRoute,
                routesBelow = listOf(MainNavRoute, privacyRoute),
            )

            // When
            viewModel.onEvent(LegalDocumentUiEvent.OnBackClicked)

            // Then
            assertEquals(
                expected = listOf(MainNavRoute, privacyRoute),
                actual = backStack.entries.value,
            )
            assertEquals(
                expected = listOf("legal_document_back_clicked" to mapOf<String, Any>("page" to "terms")),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN back was already tapped WHEN tapping it again THEN leaves no other screen`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            route = termsRoute,
            routesBelow = listOf(MainNavRoute, privacyRoute),
        )
        viewModel.onEvent(LegalDocumentUiEvent.OnBackClicked)

        // When
        viewModel.onEvent(LegalDocumentUiEvent.OnBackClicked)

        // Then
        assertEquals(
            expected = listOf(MainNavRoute, privacyRoute),
            actual = backStack.entries.value,
        )
    }

    @Test
    fun `GIVEN a native UI watches the state WHEN the text is downloaded THEN receives the skeleton and the text`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedStates = mutableListOf<LegalDocumentUiState>()
            viewModel.stateWatcher.observe { watchedStates += it }

            // When
            save(savedText)

            // Then
            assertEquals(
                expected = listOf(null, savedText),
                actual = watchedStates.map(LegalDocumentUiState::document),
            )
        }

    @Test
    fun `GIVEN a native UI watches the actions WHEN tapping an external link THEN receives the address to open`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedText = savedText)
            val watchedActions = mutableListOf<LegalDocumentUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            tapLink(LegalLink.External(EXTERNAL_URL))

            // Then
            assertEquals(
                expected = listOf<LegalDocumentUiAction>(LegalDocumentUiAction.OpenUrl(EXTERNAL_URL)),
                actual = watchedActions,
            )
        }

    private fun tapLink(link: LegalLink) {
        viewModel.onEvent(LegalDocumentUiEvent.OnLinkClicked(link))
    }

    // What a download that worked does: the device holds the text from then on.
    private fun save(
        document: LegalDocument,
        language: Language = Language.ENGLISH,
    ) {
        savedTexts.update { it + ((LegalPage.PRIVACY_POLICY to language) to document) }
    }

    private fun createLinkEvent(
        page: String,
        target: String,
    ): Pair<String, Map<String, Any>> = "legal_document_link_clicked" to mapOf(
        "page" to page,
        "target" to target,
    )

    private fun createDocument(
        title: String,
        blocks: List<LegalBlock>,
    ): LegalDocument = LegalDocument(
        title = title,
        updated = LegalDate(
            year = 2026,
            month = 11,
            day = 5,
        ),
        blocks = blocks,
    )

    private fun createSection(anchor: String): LegalBlock = LegalBlock.Section(
        anchor = anchor,
        title = createText(anchor),
    )

    private fun createParagraph(text: String): LegalBlock = LegalBlock.Paragraph(createText(text))

    private fun createText(text: String): LegalText = LegalText(
        listOf(
            LegalSpan(
                text = text,
                isBold = false,
                link = null,
            ),
        ),
    )

    private suspend fun failToDownload(): Result<Unit> = Result.failure(IllegalStateException("offline"))

    private fun TestScope.prepareScenario(
        route: LegalDocumentNavRoute = privacyRoute,
        routesBelow: List<NavKey> = listOf(MainNavRoute),
        savedText: LegalDocument? = null,
        awaitRead: suspend () -> Unit = {},
        initialDownload: suspend () -> Result<Unit> = ::awaitCancellation,
    ) {
        val navigator = Navigator()
        val recordedDownloads = mutableListOf<Pair<LegalPage, Language>>()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        downloads = recordedDownloads
        trackedEvents = recordedEvents
        download = initialDownload
        savedTexts = MutableStateFlow(emptyMap())
        savedText?.let(::save)
        appLanguage = MutableSharedFlow<Language>(replay = 1).apply { tryEmit(Language.ENGLISH) }
        backStack = AppBackStack().apply { restore(routesBelow + route) }
        backgroundScope.launch { backStack.follow(navigator.commands) }
        viewModel = LegalDocumentViewModel(
            route = route,
            navigator = navigator,
            appBackStack = backStack,
            getAppLanguageFlow = { appLanguage },
            observeLegalDocument = { page, language ->
                savedTexts.map { it[page to language] }.onStart { awaitRead() }
            },
            refreshLegalDocument = { page, language ->
                recordedDownloads += page to language
                download()
            },
            trackEvent = { name, params -> recordedEvents += name to params },
        )
        actions = mutableListOf<LegalDocumentUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
    }

    private companion object {
        const val SECURITY_ANCHOR = "security"
        const val UNKNOWN_ANCHOR = "nowhere"
        const val EXTERNAL_URL = "https://www.revenuecat.com/privacy"
    }
}
