package com.quare.bibleplanner.feature.profile.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.usecase.CalculateBibleProgressUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedBibleFlowUseCase
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.VerseModel
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.legal.LegalUrl
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DonationNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.model.route.ExpandedPhotoNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadingReminderNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.StudySuggestionNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlanStartDateFlowUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.provider.ads.testing.FakeAdsConsentService
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.core.provider.platform.domain.usecase.GetAppReviewLinkUseCase
import com.quare.bibleplanner.core.provider.platform.domain.usecase.GetAppStoreLinkUseCase
import com.quare.bibleplanner.core.provider.room.testing.FakeBibleVersionDao
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.profile.domain.usecase.GetInstagramUrlUseCase
import com.quare.bibleplanner.feature.profile.domain.usecase.GetSelectedVersionDownloadedChaptersFlowUseCase
import com.quare.bibleplanner.feature.profile.domain.usecase.ObserveShowDonateOptionUseCase
import com.quare.bibleplanner.feature.profile.domain.usecase.ProfileThemeUseCases
import com.quare.bibleplanner.feature.profile.fake.FakeLanguageProvider
import com.quare.bibleplanner.feature.profile.fake.FakeObserveBooleanRemoteConfig
import com.quare.bibleplanner.feature.profile.presentation.factory.ProfileUiStateFactory
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileMessage
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import software.quare.loadable.valueOrNull
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class ProfileViewModelTest {
    private val adsConsentService = FakeAdsConsentService(
        isPrivacyOptionsRequired = false,
        canRequestAds = true,
    )
    private val testDispatcher = UnconfinedTestDispatcher()
    private val connectionTrouble = MutableStateFlow<ConnectionTrouble?>(null)
    private lateinit var viewModel: ProfileViewModel
    private lateinit var navigator: Navigator
    private lateinit var commands: List<NavigationCommand>
    private lateinit var actions: List<ProfileUiAction>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private lateinit var shownPrompts: List<Pair<UpdateAvailability.Pending, String>>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the profile WHEN tapping a settings row THEN navigates to its screen`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val expectedRoutes = listOf(
            ProfileOptionItemType.THEME to ThemeNavRoute,
            ProfileOptionItemType.CONNECT_WATCH to ConnectWatchNavRoute,
            ProfileOptionItemType.APP_LANGUAGE to AppLanguageNavRoute,
            ProfileOptionItemType.READING_REMINDER to ReadingReminderNavRoute,
            ProfileOptionItemType.STUDY_SUGGESTION to StudySuggestionNavRoute,
            ProfileOptionItemType.BECOME_PRO to PaywallNavRoute(PaywallEntrySource.PROFILE_MENU),
            ProfileOptionItemType.EDIT_PLAN_START_DAY to EditPlanStartDateNavRoute,
            ProfileOptionItemType.DONATE to DonationNavRoute,
            ProfileOptionItemType.RELEASE_NOTES to ReleaseNotesNavRoute,
            ProfileOptionItemType.BIBLE_VERSION to BibleVersionSelectorRoute,
            ProfileOptionItemType.CONTACT_SUPPORT to ContactSupportNavRoute,
            ProfileOptionItemType.ANNOTATIONS to AnnotationsNavRoute,
            ProfileOptionItemType.GET_MOBILE_APP to MobileAppNavRoute,
        )

        // When
        expectedRoutes.forEach { (type, _) -> viewModel.onEvent(ProfileUiEvent.OnItemClick(type)) }
        runCurrent()

        // Then
        assertEquals(
            expected = expectedRoutes.map { (_, route) -> NavigationCommand.Navigate(route) },
            actual = commands,
        )
    }

    @Test
    fun `GIVEN an outage WHEN tapping the connection row THEN opens the page about its cause`() =
        runTest(testDispatcher) {
            // Given
            connectionTrouble.value = ConnectionTrouble(
                cause = ConnectionFailureCause.SERVER,
                lastAttemptAtMillis = null,
            )
            prepareScenario()
            observeStates()
            runCurrent()

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CONNECTION))
            runCurrent()

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ConnectionTroubleNavRoute(causeName = ConnectionFailureCause.SERVER.name),
                    ),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN everything working WHEN tapping the connection row THEN opens nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CONNECTION))
        runCurrent()

        // Then
        assertEquals(emptyList(), commands)
    }

    @Test
    fun `GIVEN the profile WHEN tapping the header cards THEN navigates to their screens`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ProfileUiEvent.OnProCardClick)
        viewModel.onEvent(ProfileUiEvent.OnAccountCardClick)
        viewModel.onEvent(ProfileUiEvent.OnEditProfileClick)
        viewModel.onEvent(ProfileUiEvent.OnAvatarClick)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                SubscriptionDetailsNavRoute,
                AccountDetailsNavRoute,
                EditProfileNavRoute,
                ExpandedPhotoNavRoute,
            ).map(NavigationCommand::Navigate),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN a failed payment WHEN its status repeats and then ends Pro THEN counts its warning as shown once`() =
        runTest(testDispatcher) {
            // Given
            val failedPayment = FailedPayment(
                detectedTimestamp = 1L,
                proEndTimestamp = null,
            )
            val statuses = MutableStateFlow<SubscriptionStatus?>(createPro(failedPayment))
            prepareScenario(subscriptionStatuses = statuses)

            // When
            observeStates()
            runCurrent()
            statuses.value = SubscriptionStatus.EndedByFailedPayment(
                productIdentifier = "premium",
                store = PurchaseStore.PLAY_STORE,
                managementUrl = null,
                failedPayment = failedPayment,
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.PAYMENT_FAILED_WARNING_SHOWN to mapOf<String, Any>(
                        AnalyticsParams.SOURCE to "profile",
                        AnalyticsParams.STORE to "play_store",
                        AnalyticsParams.IS_PRO to true,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a paid subscription WHEN observing the profile THEN counts no failed payment warning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(subscriptionStatuses = flowOf(createPro(failedPayment = null)))

            // When
            observeStates()
            runCurrent()

            // Then
            assertEquals(emptyList(), trackedEvents)
        }

    @Test
    fun `GIVEN a failed payment on Windows WHEN observing the profile THEN counts no warning`() =
        runTest(testDispatcher) {
            // Given
            // Why: the Windows app doesn't draw the warning yet, so nobody there sees it.
            val failedPayment = FailedPayment(
                detectedTimestamp = 1L,
                proEndTimestamp = null,
            )
            prepareScenario(
                platform = Platform.Desktop.Windows,
                subscriptionStatuses = flowOf(createPro(failedPayment)),
            )

            // When
            observeStates()
            runCurrent()

            // Then
            assertEquals(emptyList(), trackedEvents)
        }

    @Test
    fun `GIVEN the profile WHEN tapping the debug row THEN opens the debug screen without tracking it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(ProfileUiEvent.OnTesterToolsClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(NavigationCommand.Navigate(TesterToolsNavRoute)),
                actual = commands,
            )
            assertEquals(
                expected = emptyList(),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the profile WHEN tapping an option THEN tracks the clicked option`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.THEME))

        // Then
        assertEquals(
            expected = listOf("profile_option_clicked" to mapOf<String, Any>("option" to "theme")),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the profile WHEN tapping the legal rows THEN opens the texts in the app`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_POLICY))
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.TERMS))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(
                NavigationCommand.Navigate(
                    LegalDocumentNavRoute(
                        page = LegalPage.PRIVACY_POLICY,
                        anchor = null,
                    ),
                ),
                NavigationCommand.Navigate(
                    LegalDocumentNavRoute(
                        page = LegalPage.TERMS_OF_SERVICE,
                        anchor = null,
                    ),
                ),
            ),
            actual = commands,
        )
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN the web WHEN tapping the legal rows THEN opens the pages of the site and navigates nowhere`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_POLICY))
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.TERMS))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.OpenLink(LegalUrl.PRIVACY_POLICY),
                    ProfileUiAction.OpenLink(LegalUrl.TERMS_OF_SERVICE),
                ),
                actual = actions,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the Mac app WHEN tapping a legal row THEN opens the text in the app`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Desktop.MacOs)

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.TERMS))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(
                NavigationCommand.Navigate(
                    LegalDocumentNavRoute(
                        page = LegalPage.TERMS_OF_SERVICE,
                        anchor = null,
                    ),
                ),
            ),
            actual = commands,
        )
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN ads consent WHEN tapping privacy options THEN opens the consent form`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_OPTIONS))
        runCurrent()

        // Then
        assertEquals(
            expected = 1,
            actual = adsConsentService.privacyOptionsShownCount,
        )
        assertEquals(
            expected = emptyList(),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN a portuguese app WHEN tapping instagram THEN opens the brazilian profile`() = runTest(testDispatcher) {
        // Given
        prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.INSTAGRAM))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(ProfileUiAction.OpenLink("https://www.instagram.com/bible.planner.brasil")),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN a spanish app WHEN tapping instagram THEN opens the spanish profile`() = runTest(testDispatcher) {
        // Given
        prepareScenario(appLanguage = Language.SPANISH)

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.INSTAGRAM))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(ProfileUiAction.OpenLink("https://www.instagram.com/bible.planner.espanol")),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN an english app WHEN tapping instagram THEN opens the default profile`() = runTest(testDispatcher) {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.INSTAGRAM))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(ProfileUiAction.OpenLink("https://www.instagram.com/bible.planner")),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN the desktop app WHEN tapping rate app THEN opens the store link of the platform`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Desktop.Linux)

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(ProfileUiAction.OpenLink("https://bibleplanner.app")),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN the web app WHEN tapping rate app THEN asks which store to open without opening a link`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            val states = observeStates()

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            runCurrent()

            // Then
            assertTrue(states.last().isRatingStoreChooserVisible)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the chooser in portuguese WHEN picking google play THEN opens the listing and closes the chooser`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                appLanguage = Language.PORTUGUESE_BRAZIL,
                platform = Platform.Web,
            )
            val states = observeStates()
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))

            // When
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.OpenLink(
                        "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=pt-BR",
                    ),
                ),
                actual = actions,
            )
            assertFalse(states.last().isRatingStoreChooserVisible)
        }

    @Test
    fun `GIVEN the chooser in spanish WHEN picking the app store THEN opens its review and closes the chooser`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                appLanguage = Language.SPANISH,
                platform = Platform.Web,
            )
            val states = observeStates()
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))

            // When
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.OpenLink(
                        "https://apps.apple.com/es/app/bible-planner-reading-plans/id6756151777?action=write-review",
                    ),
                ),
                actual = actions,
            )
            assertFalse(states.last().isRatingStoreChooserVisible)
        }

    @Test
    fun `GIVEN a store just picked WHEN the click is repeated THEN opens the store only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))

            // When
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.OpenLink(
                        "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=en",
                    ),
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN the store chooser WHEN cancelling it THEN closes it and opens nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Web)
        val states = observeStates()
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))

        // When
        viewModel.onEvent(ProfileUiEvent.OnRatingStoreChooserDismiss)
        runCurrent()

        // Then
        assertFalse(states.last().isRatingStoreChooserVisible)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a cancelled store chooser WHEN tapping rate app again THEN shows the chooser again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            val states = observeStates()
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreChooserDismiss)

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            runCurrent()

            // Then
            assertTrue(states.last().isRatingStoreChooserVisible)
        }

    @Test
    fun `GIVEN a store already picked WHEN tapping rate app again THEN shows the chooser again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            val states = observeStates()
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            runCurrent()

            // Then
            assertTrue(states.last().isRatingStoreChooserVisible)
        }

    @Test
    fun `GIVEN a reopened store chooser WHEN picking another store THEN opens that store too`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))

            // When
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.APP_STORE))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.OpenLink(
                        "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=en",
                    ),
                    ProfileUiAction.OpenLink(
                        "https://apps.apple.com/us/app/bible-planner-reading-plans/id6756151777?action=write-review",
                    ),
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN the android app WHEN tapping rate app THEN opens google play without a chooser`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Android)
            val states = observeStates()

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.OpenLink(
                        "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=en",
                    ),
                ),
                actual = actions,
            )
            assertFalse(states.last().isRatingStoreChooserVisible)
        }

    @Test
    fun `GIVEN the ios app WHEN tapping rate app THEN opens the app store review without a chooser`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Ios)
            val states = observeStates()

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.OpenLink("https://apps.apple.com/app/id6756151777?action=write-review"),
                ),
                actual = actions,
            )
            assertFalse(states.last().isRatingStoreChooserVisible)
        }

    @Test
    fun `GIVEN the store chooser WHEN picking google play THEN tracks the play store click`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))

            // When
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))

            // Then
            assertEquals(
                expected = "rate_app_store_clicked" to mapOf<String, Any>("store" to "play_store"),
                actual = trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the store chooser WHEN picking the app store THEN tracks the app store click`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))

            // When
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.APP_STORE))

            // Then
            assertEquals(
                expected = "rate_app_store_clicked" to mapOf<String, Any>("store" to "app_store"),
                actual = trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the store chooser WHEN cancelling it THEN tracks the dismissal`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Web)
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))

        // When
        viewModel.onEvent(ProfileUiEvent.OnRatingStoreChooserDismiss)

        // Then
        assertEquals(
            expected = "rate_app_store_dismissed" to emptyMap<String, Any>(),
            actual = trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN a store already picked WHEN a late click and dismiss arrive THEN tracks neither`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP))
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))

            // When
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreClick(RatingStore.PLAY_STORE))
            viewModel.onEvent(ProfileUiEvent.OnRatingStoreChooserDismiss)

            // Then
            assertEquals(
                expected = listOf("profile_option_clicked", "rate_app_store_clicked"),
                actual = trackedEvents.map { it.first },
            )
        }

    @Test
    fun `GIVEN some reading progress WHEN tapping delete progress THEN opens the delete progress confirmation`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(hasReadingProgress = true)

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_PROGRESS))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(NavigationCommand.Navigate(DeleteAllProgressNavRoute)),
                actual = commands,
            )
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN no reading progress WHEN tapping delete progress THEN tells there is nothing to delete`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(hasReadingProgress = false)

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_PROGRESS))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(ProfileUiAction.ShowNoProgressToDelete),
                actual = actions,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a link just opened WHEN tapping the link again THEN opens it only once`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Web)
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_POLICY))

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_POLICY))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<ProfileUiAction>(ProfileUiAction.OpenLink(LegalUrl.PRIVACY_POLICY)),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN a link opened a while ago WHEN tapping the link again THEN opens it again`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Web)
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.TERMS))
        advanceTimeBy(1.seconds + 1.milliseconds)

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.TERMS))
        runCurrent()

        // Then
        assertEquals(
            expected = List(2) { ProfileUiAction.OpenLink(LegalUrl.TERMS_OF_SERVICE) },
            actual = actions,
        )
    }

    @Test
    fun `GIVEN the privacy options form open WHEN tapping privacy options again THEN opens the form once`() =
        runTest(testDispatcher) {
            // Given
            adsConsentService.privacyOptionsDismissal = CompletableDeferred()
            prepareScenario()
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_OPTIONS))

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_OPTIONS))
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = adsConsentService.privacyOptionsShownCount,
            )
        }

    @Test
    fun `GIVEN the privacy options form closed WHEN tapping privacy options again THEN opens the form again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_OPTIONS))

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_OPTIONS))
            runCurrent()

            // Then
            assertEquals(
                expected = 2,
                actual = adsConsentService.privacyOptionsShownCount,
            )
        }

    @Test
    fun `GIVEN a privacy options form that never reports back WHEN tapping it again later THEN opens the form again`() =
        runTest(testDispatcher) {
            // Given
            adsConsentService.privacyOptionsDismissal = CompletableDeferred()
            prepareScenario()
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_OPTIONS))
            advanceTimeBy(5.seconds + 1.milliseconds)

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_OPTIONS))
            runCurrent()

            // Then
            assertEquals(
                expected = 2,
                actual = adsConsentService.privacyOptionsShownCount,
            )
        }

    @Test
    fun `GIVEN no progress still being read WHEN tapping delete progress again THEN says nothing to delete once`() =
        runTest(testDispatcher) {
            // Given
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            prepareScenario(hasReadingProgress = false)
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_PROGRESS))

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_PROGRESS))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(ProfileUiAction.ShowNoProgressToDelete),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a connection WHEN tapping the account rows THEN navigates to their flows`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isConnected = true)

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_ACCOUNT))
        viewModel.onEvent(ProfileUiEvent.OnLoginClick)
        viewModel.onEvent(ProfileUiEvent.OnLogoutClick)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                DeleteAccountNavRoute,
                LoginNavRoute(notifyResultViaSnackbar = false),
                LogoutNavRoute,
            ).map(NavigationCommand::Navigate),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN no connection WHEN tapping the account rows THEN explains each one requires internet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isConnected = false)

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_ACCOUNT))
            viewModel.onEvent(ProfileUiEvent.OnLoginClick)
            viewModel.onEvent(ProfileUiEvent.OnLogoutClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    ProfileMessage.DELETE_ACCOUNT_REQUIRES_INTERNET,
                    ProfileMessage.LOGIN_REQUIRES_INTERNET,
                    ProfileMessage.LOGOUT_REQUIRES_INTERNET,
                ).map(ProfileUiAction::ShowSnackbar),
                actual = actions,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN an available update WHEN checking for updates THEN shows the manual update prompt`() =
        runTest(testDispatcher) {
            // Given
            val availability = UpdateAvailability.Available(versionName = "3.0.0")
            prepareScenario(checkForUpdate = { availability })

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(availability to UpdatePromptSource.MANUAL),
                actual = shownPrompts,
            )
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a downloaded update WHEN checking for updates THEN shows the manual update prompt`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(checkForUpdate = { UpdateAvailability.Downloaded })

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Pair<UpdateAvailability.Pending, String>>(
                    UpdateAvailability.Downloaded to UpdatePromptSource.MANUAL,
                ),
                actual = shownPrompts,
            )
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the app is up to date WHEN checking for updates THEN says it is up to date`() = runTest(testDispatcher) {
        // Given
        prepareScenario(checkForUpdate = { UpdateAvailability.NotAvailable })

        // When
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<ProfileUiAction>(ProfileUiAction.ShowSnackbar(ProfileMessage.UP_TO_DATE)),
            actual = actions,
        )
        assertTrue(shownPrompts.isEmpty())
    }

    @Test
    fun `GIVEN the update check fails WHEN checking for updates THEN says the check failed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(checkForUpdate = { UpdateAvailability.CheckFailed })

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ProfileUiAction>(
                    ProfileUiAction.ShowSnackbar(ProfileMessage.UPDATE_CHECK_FAILED),
                ),
                actual = actions,
            )
            assertTrue(shownPrompts.isEmpty())
        }

    @Test
    fun `GIVEN an update check in flight WHEN observing the state THEN shows the check as running`() =
        runTest(testDispatcher) {
            // Given
            val pendingCheck = CompletableDeferred<UpdateAvailability>()
            prepareScenario(checkForUpdate = pendingCheck::await)
            val states = observeStates()

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))
            runCurrent()

            // Then
            assertTrue(states.last().isCheckingForUpdate)
        }

    @Test
    fun `GIVEN an update check in flight WHEN tapping check for updates again THEN checks only once`() =
        runTest(testDispatcher) {
            // Given
            val pendingCheck = CompletableDeferred<UpdateAvailability>()
            var checks = 0
            prepareScenario(
                checkForUpdate = {
                    checks++
                    pendingCheck.await()
                },
            )
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))

            // When
            viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = checks,
            )
        }

    @Test
    fun `GIVEN a finished update check WHEN observing the state THEN no check is running`() = runTest(testDispatcher) {
        // Given
        val pendingCheck = CompletableDeferred<UpdateAvailability>()
        prepareScenario(checkForUpdate = pendingCheck::await)
        val states = observeStates()
        viewModel.onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE))

        // When
        pendingCheck.complete(UpdateAvailability.NotAvailable)
        runCurrent()

        // Then
        assertFalse(states.last().isCheckingForUpdate)
    }

    @Test
    fun `GIVEN the profile sources WHEN observing the state THEN reduces them into the screen state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val states = observeStates()

            // Then
            assertEquals(
                expected = Language.ENGLISH,
                actual = states.last().selectedLanguage.valueOrNull(),
            )
        }

    private fun TestScope.observeStates(): List<ProfileUiState> = mutableListOf<ProfileUiState>().also { collected ->
        backgroundScope.launch { viewModel.uiState.collect { collected += it } }
    }

    private fun createPro(failedPayment: FailedPayment?): SubscriptionStatus = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = "premium",
        purchaseTimestamp = null,
        expirationTimestamp = null,
        willRenew = true,
        store = PurchaseStore.PLAY_STORE,
        managementUrl = null,
        failedPayment = failedPayment,
    )

    private fun TestScope.prepareScenario(
        appLanguage: Language = Language.ENGLISH,
        platform: Platform = Platform.Android,
        isConnected: Boolean = true,
        hasReadingProgress: Boolean = false,
        subscriptionStatuses: Flow<SubscriptionStatus?>? = null,
        checkForUpdate: suspend () -> UpdateAvailability = { UpdateAvailability.NotAvailable },
    ) {
        val collectedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        val collectedPrompts = mutableListOf<Pair<UpdateAvailability.Pending, String>>()
        trackedEvents = collectedEvents
        shownPrompts = collectedPrompts
        navigator = Navigator()
        val languageProvider = FakeLanguageProvider(appLanguage)
        val bibleRepository = FakeBibleRepository(
            bibles = emptyList(),
            selectedVersionId = "ACF",
        )
        val getSelectedBible = GetSelectedBibleFlowUseCase(bibleRepository)
        viewModel = ProfileViewModel(
            calculateBibleProgress = CalculateBibleProgressUseCase(
                FakeBooksRepository(
                    books = listOf(
                        BookDataModel(
                            id = BookId.GEN,
                            chapters = listOf(
                                BookChapterModel(
                                    number = 1,
                                    verses = listOf(
                                        VerseModel(
                                            number = 1,
                                            isRead = hasReadingProgress,
                                        ),
                                        VerseModel(
                                            number = 2,
                                            isRead = false,
                                        ),
                                    ),
                                    isRead = false,
                                    readUpdatedAt = null,
                                ),
                            ),
                            isRead = false,
                            isFavorite = false,
                        ),
                    ),
                ),
            ),
            getInstagramUrl = GetInstagramUrlUseCase(languageProvider),
            platform = platform,
            getAppReviewLink = GetAppReviewLinkUseCase(
                platform = platform,
                getAppStoreLink = GetAppStoreLinkUseCase(
                    platform = platform,
                    languageProvider = languageProvider,
                ),
            ),
            isConnected = { isConnected },
            checkForUpdate = checkForUpdate,
            showUpdatePrompt = { availability, source -> collectedPrompts += availability to source },
            adsConsentService = adsConsentService,
            navigator = navigator,
            uiStateFactory = ProfileUiStateFactory(
                getSubscriptionStatusFlow = subscriptionStatuses?.let { statuses ->
                    GetSubscriptionStatusFlowUseCase { statuses }
                },
                isInstagramLinkVisible = { flowOf(false) },
                shouldShowDonateOption = ObserveShowDonateOptionUseCase(FakeObserveBooleanRemoteConfig(false)),
                getPlanStartDate = GetPlanStartDateFlowUseCase(
                    FakePlanRepository(
                        plans = emptyMap(),
                        startDate = null,
                        selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
                    ),
                ),
                themeUseCases = ProfileThemeUseCases(
                    getThemeOptionFlow = { flowOf(Theme.SYSTEM) },
                    getContrastTypeFlow = { flowOf(ContrastType.Standard) },
                    getIsDynamicColorsEnabledFlow = { flowOf(false) },
                    isDynamicColorSupported = { false },
                ),
                sessionStatus = MutableStateFlow(SessionStatus.NotAuthenticated()),
                observeUserProfile = { flowOf(null) },
                bibleVersionDao = FakeBibleVersionDao(versions = emptyList()),
                getSelectedVersionDownloadedChapters = GetSelectedVersionDownloadedChaptersFlowUseCase(
                    getSelectedBible,
                ),
                getSelectedBible = getSelectedBible,
                getAppLanguageFlow = { flowOf(appLanguage) },
                observeActiveReadingReminder = {
                    flowOf(
                        ReadingReminderSettingsModel(
                            isEnabled = true,
                            time = LocalTime(
                                hour = 7,
                                minute = 0,
                            ),
                        ),
                    )
                },
                observeStudySuggestionSettings = {
                    flowOf(
                        StudySuggestionSettingsModel(
                            isEnabled = true,
                            mode = StudySuggestionMode.DIALOG,
                        ),
                    )
                },
                getSelectedVersionId = { flowOf("NVI") },
                observeAnnotatedPassages = { flowOf(emptyList()) },
                observeVersionAnnotationCounts = { flowOf(emptyList()) },
                adsConsentService = adsConsentService,
                platform = platform,
                getToday = { LocalDate.parse("2026-01-01") },
                observeToday = { flowOf(LocalDate.parse("2026-01-01")) },
                isTestSignInAvailable = { false },
                observeConnectionTrouble = { connectionTrouble },
            ),
            trackEvent = { name, params -> collectedEvents += name to params },
        )
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        actions = mutableListOf<ProfileUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
    }
}
