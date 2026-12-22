package com.quare.bibleplanner.feature.mobileapp.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.core.provider.platform.domain.usecase.GetAppStoreLinkUseCase
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiAction
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class MobileAppViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var viewModel: MobileAppViewModel
    private lateinit var actions: List<MobileAppUiAction>
    private lateinit var commands: List<NavigationCommand>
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
    fun `GIVEN the web in English WHEN clicking the App Store THEN opens the App Store listing in English`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(listOf<MobileAppUiAction>(MobileAppUiAction.OpenLink(APP_STORE_ENGLISH_URL)), actions)
        }

    @Test
    fun `GIVEN the web in English WHEN clicking Google Play THEN opens the Google Play listing in English`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(listOf<MobileAppUiAction>(MobileAppUiAction.OpenLink(PLAY_STORE_ENGLISH_URL)), actions)
        }

    @Test
    fun `GIVEN the Mac in English WHEN clicking the App Store THEN opens the App Store listing and not the website`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Desktop.MacOs)

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(listOf<MobileAppUiAction>(MobileAppUiAction.OpenLink(APP_STORE_ENGLISH_URL)), actions)
        }

    @Test
    fun `GIVEN the Mac in English WHEN clicking Google Play THEN opens Google Play and not the App Store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Desktop.MacOs)

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(listOf<MobileAppUiAction>(MobileAppUiAction.OpenLink(PLAY_STORE_ENGLISH_URL)), actions)
        }

    @Test
    fun `GIVEN the app in Portuguese WHEN clicking the App Store THEN opens the Brazilian App Store listing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(language = Language.PORTUGUESE_BRAZIL)

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(
                listOf<MobileAppUiAction>(
                    MobileAppUiAction.OpenLink(
                        "https://apps.apple.com/br/app/bible-planner-reading-plans/id6756151777",
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the app in Portuguese WHEN clicking Google Play THEN opens the Google Play listing in Portuguese`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(language = Language.PORTUGUESE_BRAZIL)

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(
                listOf<MobileAppUiAction>(
                    MobileAppUiAction.OpenLink(
                        "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=pt-BR",
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the app in Spanish WHEN clicking the App Store THEN opens the Spanish App Store listing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(language = Language.SPANISH)

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(
                listOf<MobileAppUiAction>(
                    MobileAppUiAction.OpenLink(
                        "https://apps.apple.com/es/app/bible-planner-reading-plans/id6756151777",
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the app in Spanish WHEN clicking Google Play THEN opens the Google Play listing in Spanish`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(language = Language.SPANISH)

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(
                listOf<MobileAppUiAction>(
                    MobileAppUiAction.OpenLink(
                        "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=es",
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the App Store was opened WHEN clicking Google Play THEN opens Google Play too`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
            runCurrent()

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(
                listOf<MobileAppUiAction>(
                    MobileAppUiAction.OpenLink(APP_STORE_ENGLISH_URL),
                    MobileAppUiAction.OpenLink(PLAY_STORE_ENGLISH_URL),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the dialog WHEN clicking the App Store THEN the dialog stays open`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
        runCurrent()

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the dialog WHEN clicking Google Play THEN the dialog stays open`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE))
        runCurrent()

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the dialog WHEN clicking the App Store THEN tracks the click with the app_store store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>("mobile_app_store_clicked" to mapOf("store" to "app_store")),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the dialog WHEN clicking Google Play THEN tracks the click with the play_store store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>("mobile_app_store_clicked" to mapOf("store" to "play_store")),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the dialog WHEN closing it THEN pops only the route of this dialog`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(MobileAppUiEvent.Dismiss)
        runCurrent()

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBackFrom(MobileAppNavRoute)), commands)
    }

    @Test
    fun `GIVEN a close already reported WHEN it is reported again THEN no command pops another screen`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(MobileAppUiEvent.Dismiss)
            runCurrent()

            // When
            viewModel.onEvent(MobileAppUiEvent.Dismiss)
            runCurrent()

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.NavigateBackFrom(MobileAppNavRoute),
                    NavigationCommand.NavigateBackFrom(MobileAppNavRoute),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN the dialog WHEN closing it THEN tracks the dismissal`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(MobileAppUiEvent.Dismiss)
        runCurrent()

        // Then
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("mobile_app_dismissed" to emptyMap()),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the dialog WHEN closing it THEN opens no link`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(MobileAppUiEvent.Dismiss)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a native UI watches the actions WHEN clicking the App Store THEN receives the App Store link`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedActions = mutableListOf<MobileAppUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }
            runCurrent()

            // When
            viewModel.onEvent(MobileAppUiEvent.StoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(listOf<MobileAppUiAction>(MobileAppUiAction.OpenLink(APP_STORE_ENGLISH_URL)), watchedActions)
        }

    private fun TestScope.prepareScenario(
        platform: Platform = Platform.Web,
        language: Language = Language.ENGLISH,
    ) {
        val navigator = Navigator()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = recordedEvents
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        viewModel = MobileAppViewModel(
            getAppStoreLink = GetAppStoreLinkUseCase(
                platform = platform,
                languageProvider = FakeLanguageProvider(language),
            ),
            navigator = navigator,
            trackEvent = { name, params -> recordedEvents += name to params },
        )
        actions = mutableListOf<MobileAppUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
        runCurrent()
    }

    companion object {
        private const val APP_STORE_ENGLISH_URL =
            "https://apps.apple.com/us/app/bible-planner-reading-plans/id6756151777"
        private const val PLAY_STORE_ENGLISH_URL =
            "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=en"
    }
}

private class FakeLanguageProvider(
    private val appLanguage: Language,
) : LanguageProvider {
    override fun getDeviceLanguage(): Language = error("unused")

    override fun getAppLanguage(): Language = appLanguage
}
