package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.completion.CompletedDayRegistry
import com.quare.bibleplanner.windows.bridge.screen.navigation.RouteRegistry
import com.quare.bibleplanner.windows.bridge.screen.reader.ReaderMapper
import com.quare.bibleplanner.windows.bridge.screen.signin.SignInPages
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.Json
import org.koin.core.Koin

// Why: the names the C# app opens the screens by. A screen of the back stack gets its route by the id it was listed with.
@OptIn(SupabaseExperimental::class)
internal fun createScreenFactories(
    koin: Koin,
    json: Json,
): Map<String, (route: Int?) -> BridgeScreen> {
    val routeRegistry = RouteRegistry()
    val signInPages = SignInPages()
    val completedDays = CompletedDayRegistry()
    val readerMapper = ReaderMapper(getDayId = completedDays::getId)
    koin
        .get<SupabaseClient>()
        .auth.config.urlLauncher = signInPages
    return mapOf(
        "app" to {
            createAppScreen(
                koin = koin,
                json = json,
            )
        },
        "connection" to {
            createConnectionScreen(
                koin = koin,
                json = json,
            )
        },
        "connectionTrouble" to { route ->
            createConnectionTroubleScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<ConnectionTroubleNavRoute>(route),
            )
        },
        "downloads" to {
            createDownloadsScreen(
                koin = koin,
                json = json,
            )
        },
        "navigation" to {
            createNavigationScreen(
                koin = koin,
                json = json,
                routeRegistry = routeRegistry,
            )
        },
        "readingPlan" to {
            createReadingPlanScreen(
                koin = koin,
                json = json,
            )
        },
        "books" to {
            createBooksScreen(
                koin = koin,
                json = json,
            )
        },
        "bookDetails" to { route ->
            createBookDetailsScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<BookDetailsNavRoute>(route),
            )
        },
        "bookFinale" to { route ->
            createBookFinaleScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<BookFinaleNavRoute>(route),
            )
        },
        "episodes" to {
            createEpisodesScreen(
                koin = koin,
                json = json,
            )
        },
        "series" to { route ->
            createSeriesScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<EpisodeSeriesNavRoute>(route),
            )
        },
        "bookSeries" to { route ->
            createBookSeriesScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<BookDetailsNavRoute>(route),
            )
        },
        "episodePlayer" to { route ->
            createEpisodePlayerScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<EpisodePlayerNavRoute>(route),
            )
        },
        "episodeBar" to {
            createEpisodeBarScreen(
                koin = koin,
                json = json,
            )
        },
        "paywall" to { route ->
            createPaywallScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<PaywallNavRoute>(route),
            )
        },
        "subscription" to {
            createSubscriptionScreen(
                koin = koin,
                json = json,
            )
        },
        "donation" to {
            createDonationScreen(
                koin = koin,
                json = json,
            )
        },
        "pixQr" to {
            createPixQrScreen(
                koin = koin,
                json = json,
            )
        },
        "deleteColor" to { route ->
            createDeleteColorScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<DeleteHighlightColorNavRoute>(route),
            )
        },
        "congrats" to {
            createCongratsScreen(
                koin = koin,
                json = json,
            )
        },
        "day" to { route ->
            createDayScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<DayNavRoute>(route),
            )
        },
        "dayStudyCard" to { route ->
            createDayStudyCardScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<DayNavRoute>(route),
            )
        },
        "dayStudy" to { route ->
            createDayStudyScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<DayStudyNavRoute>(route),
            )
        },
        "chapterStudy" to { route ->
            createChapterStudyScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<ChapterStudyNavRoute>(route),
            )
        },
        "chat" to { route ->
            createChatScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<ChatNavRoute>(route),
            )
        },
        "proLimit" to { route ->
            createProLimitScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<PaywallTeaserNavRoute>(route),
            )
        },
        "reader" to { route ->
            createReaderScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<ReadNavRoute>(route),
                mapper = readerMapper,
            )
        },
        "readerListening" to { route ->
            createReaderListeningScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<ReadNavRoute>(route),
            )
        },
        "miniPlayer" to {
            createMiniPlayerScreen(
                koin = koin,
                json = json,
            )
        },
        "player" to {
            createPlayerScreen(
                koin = koin,
                json = json,
            )
        },
        "readerAppearance" to {
            createReaderAppearanceScreen(
                koin = koin,
                json = json,
                mapper = readerMapper,
            )
        },
        "verseSelection" to {
            createVerseSelectionScreen(
                koin = koin,
                json = json,
            )
        },
        "verseNote" to { route ->
            createVerseNoteScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<VerseNoteNavRoute>(route),
            )
        },
        "shareVerse" to { route ->
            createShareVerseScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<ShareVerseNavRoute>(route),
            )
        },
        "shareVerseImage" to { route ->
            createShareImageScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<ShareVerseImageNavRoute>(route),
            )
        },
        "annotations" to {
            createAnnotationsScreen(
                koin = koin,
                json = json,
            )
        },
        "profile" to {
            createProfileScreen(
                koin = koin,
                json = json,
            )
        },
        "completion" to { route ->
            createCompletionScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<DayReadingCompleteNavRoute>(route),
            )
        },
        "completionBanner" to { day ->
            createCompletionBannerScreen(
                koin = koin,
                json = json,
                day = completedDays.requireDay(day),
            )
        },
        "backgroundStudies" to {
            createBackgroundStudiesScreen(
                koin = koin,
                json = json,
            )
        },
        "studySuggestion" to {
            createStudySuggestionScreen(
                koin = koin,
                json = json,
            )
        },
        "theme" to {
            createThemeScreen(
                koin = koin,
                json = json,
            )
        },
        "language" to {
            createLanguageScreen(
                koin = koin,
                json = json,
            )
        },
        "login" to { route ->
            createLoginScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<LoginNavRoute>(route),
                signInPages = signInPages,
            )
        },
        "loginWarning" to { route ->
            createLoginWarningScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<LoginWarningNavRoute>(route),
            )
        },
        "loginNudge" to {
            createLoginNudgeScreen(
                koin = koin,
                json = json,
            )
        },
        "logout" to {
            createLogoutScreen(
                koin = koin,
                json = json,
            )
        },
        "accountDetails" to {
            createAccountDetailsScreen(
                koin = koin,
                json = json,
            )
        },
        "renameDevice" to { route ->
            createRenameDeviceScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<RenameDeviceNavRoute>(route),
            )
        },
        "cover" to {
            createCoverScreen(
                koin = koin,
                json = json,
            )
        },
        "audio" to {
            createAudioScreen(
                koin = koin,
                json = json,
            )
        },
        "inAppUpdate" to { route ->
            createInAppUpdateScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<InAppUpdateNavRoute>(route),
            )
        },
        "store" to {
            createStoreScreen(
                koin = koin,
                json = json,
            )
        },
        "reminders" to {
            createRemindersScreen(
                koin = koin,
                json = json,
            )
        },
        "readingReminder" to {
            createReadingReminderScreen(
                koin = koin,
                json = json,
            )
        },
        "releaseNotes" to {
            createReleaseNotesScreen(
                koin = koin,
                json = json,
            )
        },
        "legal" to { route ->
            createLegalScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<LegalDocumentNavRoute>(route),
            )
        },
        "support" to {
            createSupportScreen(
                koin = koin,
                json = json,
            )
        },
        "watch" to {
            createWatchScreen(
                koin = koin,
                json = json,
            )
        },
        "mobileApp" to {
            createMobileAppScreen(
                koin = koin,
                json = json,
            )
        },
        "deleteAccount" to {
            createDeleteAccountScreen(
                koin = koin,
                json = json,
            )
        },
        "editProfile" to {
            createEditProfileScreen(
                koin = koin,
                json = json,
            )
        },
        "editName" to {
            createEditNameScreen(
                koin = koin,
                json = json,
            )
        },
        "photoSource" to { route ->
            createPhotoSourceScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<NavRoute>(route),
            )
        },
        "cropPhoto" to { route ->
            createCropPhotoScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<CropPhotoNavRoute>(route),
            )
        },
        "bibleVersions" to {
            createVersionsScreen(
                koin = koin,
                json = json,
            )
        },
        "deleteVersion" to { route ->
            createDeleteVersionScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<DeleteVersionNavRoute>(route),
            )
        },
        "pendingBibleUpdates" to {
            createPendingUpdatesScreen(
                koin = koin,
                json = json,
            )
        },
        "editPlanStartDate" to {
            createStartDateScreen(
                koin = koin,
                json = json,
            )
        },
        "deleteAllProgress" to {
            createDeleteProgressScreen(
                koin = koin,
                json = json,
            )
        },
        "deleteNotes" to { route ->
            createDeleteNotesScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<DeleteNotesRoute>(route),
            )
        },
        "addNotesFreeWarning" to { route ->
            createNotesLimitScreen(
                koin = koin,
                json = json,
                route = routeRegistry.requireRouteOf<AddNotesFreeWarningNavRoute>(route),
            )
        },
    )
}
