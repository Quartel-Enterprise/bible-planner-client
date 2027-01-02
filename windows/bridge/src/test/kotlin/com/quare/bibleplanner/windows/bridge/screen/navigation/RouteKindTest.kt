package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatEntrySource
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.DonationNavRoute
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.ExpandedPhotoNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
import com.quare.bibleplanner.core.model.route.NotificationPermissionNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.model.route.PixQrNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.core.model.route.ReadingReminderNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudySuggestionNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import io.github.vinceglb.filekit.PlatformFile
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RouteKindTest {
    @Test
    fun `GIVEN every route the app draws WHEN getting its kind THEN each has its own`() {
        // Given
        val routes = listOf(
            MainNavRoute,
            DayNavRoute(
                dayNumber = 2,
                weekNumber = 1,
                readingPlanType = "BOOKS",
            ),
            BookDetailsNavRoute(bookId = "GEN"),
            ReadNavRoute(
                bookId = "GEN",
                chapterNumber = 1,
                isChapterRead = false,
                isFromBookDetails = false,
                targetVerseNumbers = emptyList(),
            ),
            BibleVersionSelectorRoute,
            AnnotationsNavRoute,
            ShareVerseImageNavRoute(
                bookId = "GEN",
                chapterNumber = 1,
                verseNumbers = listOf(1),
                phraseQuote = null,
            ),
            ReaderAppearanceNavRoute,
            VerseSelectionNavRoute,
            VerseNoteNavRoute(
                bibleVersionId = "NVI",
                bookId = "GEN",
                chapterNumber = 1,
                verseNumbers = listOf(1),
                noteId = null,
                phraseQuote = null,
            ),
            ShareVerseNavRoute(
                bookId = "GEN",
                chapterNumber = 1,
                verseNumbers = listOf(1),
                phraseQuote = null,
            ),
            DeleteVersionNavRoute(versionId = "NVI"),
            PendingBibleUpdatesNavRoute,
            DeleteNotesRoute(
                readingPlanType = "BOOKS",
                week = 1,
                day = 2,
            ),
            EditPlanStartDateNavRoute,
            DeleteAllProgressNavRoute,
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = 3,
                type = AddNotesFreeWarningType.DAY,
            ),
            ThemeNavRoute,
            AppLanguageNavRoute,
            LoginNavRoute(notifyResultViaSnackbar = false),
            LoginWarningNavRoute(reason = "preferences_theme"),
            LoginSyncNudgeNavRoute,
            LogoutNavRoute,
            AccountDetailsNavRoute,
            RenameDeviceNavRoute(
                deviceRowId = "1",
                currentName = "PC",
            ),
            DeleteAccountNavRoute,
            EditProfileNavRoute,
            EditNameNavRoute,
            EditPhotoSourceNavRoute,
            CropPhotoNavRoute(PlatformFile(File("C:/photo.jpg"))),
            DayStudyNavRoute(
                dayNumber = 2,
                weekNumber = 1,
                readingPlanType = "BOOKS",
            ),
            ChapterStudyNavRoute(
                bookId = "GEN",
                chapterNumber = 1,
                isCompanion = false,
            ),
            PaywallTeaserNavRoute(PaywallTeaserReason.CHAPTER_STUDY_LIMIT),
            ChatNavRoute(
                source = ChatEntrySource.DAY_FAB,
                dayNumber = 2,
                weekNumber = 1,
                readingPlanType = "BOOKS",
                bookId = null,
                chapterNumber = null,
            ),
            DayReadingCompleteNavRoute(
                dayNumber = 2,
                weekNumber = 1,
                readingPlanType = "BOOKS",
            ),
            StudySuggestionNavRoute,
            ChapterListeningPlayerNavRoute,
            ReleaseNotesNavRoute,
            LegalDocumentNavRoute(
                page = LegalPage.PRIVACY_POLICY,
                anchor = null,
            ),
            ContactSupportNavRoute,
            ConnectWatchNavRoute,
            MobileAppNavRoute,
            ReadingReminderNavRoute,
            EpisodeSeriesNavRoute(bookId = "GEN"),
            PaywallNavRoute(PaywallEntrySource.PROFILE_MENU),
            CongratsNavRoute,
            SubscriptionDetailsNavRoute,
            DonationNavRoute,
            PixQrNavRoute,
            DeleteHighlightColorNavRoute(colorKey = "c:200:60"),
            EpisodePlayerNavRoute(
                bookId = "GEN",
                episodeNumber = 2,
            ),
            ExpandedPhotoNavRoute,
            InAppUpdateNavRoute(
                versionName = null,
                source = "test",
            ),
            BookFinaleNavRoute(bookId = "GEN"),
        )

        // When
        val kinds = routes.map { route -> route.toRouteKindOrNull() }

        // Then
        assertEquals(
            listOf<RouteKind?>(
                RouteKind.Main,
                RouteKind.Day,
                RouteKind.BookDetails,
                RouteKind.Reader,
                RouteKind.BibleVersions,
                RouteKind.Annotations,
                RouteKind.ShareVerseImage,
                RouteKind.ReaderAppearance,
                RouteKind.VerseSelection,
                RouteKind.VerseNote,
                RouteKind.ShareVerse,
                RouteKind.DeleteVersion,
                RouteKind.PendingBibleUpdates,
                RouteKind.DeleteNotes,
                RouteKind.EditPlanStartDate,
                RouteKind.DeleteAllProgress,
                RouteKind.AddNotesFreeWarning,
                RouteKind.Theme,
                RouteKind.Language,
                RouteKind.Login,
                RouteKind.LoginWarning,
                RouteKind.LoginNudge,
                RouteKind.Logout,
                RouteKind.AccountDetails,
                RouteKind.RenameDevice,
                RouteKind.DeleteAccount,
                RouteKind.EditProfile,
                RouteKind.EditName,
                RouteKind.PhotoSource,
                RouteKind.CropPhoto,
                RouteKind.DayStudy,
                RouteKind.ChapterStudy,
                RouteKind.ProLimit,
                RouteKind.Chat,
                RouteKind.Completion,
                RouteKind.StudySuggestion,
                RouteKind.Player,
                RouteKind.ReleaseNotes,
                RouteKind.Legal,
                RouteKind.Support,
                RouteKind.Watch,
                RouteKind.MobileApp,
                RouteKind.ReadingReminder,
                RouteKind.Series,
                RouteKind.Paywall,
                RouteKind.Congrats,
                RouteKind.Subscription,
                RouteKind.Donation,
                RouteKind.PixQr,
                RouteKind.DeleteColor,
                RouteKind.EpisodePlayer,
                RouteKind.ExpandedPhoto,
                RouteKind.InAppUpdate,
                RouteKind.BookFinale,
            ),
            kinds,
        )
    }

    @Test
    fun `GIVEN a route the app does not draw WHEN getting its kind THEN there is none`() {
        // Given
        val route = NotificationPermissionNavRoute

        // When
        val kind = route.toRouteKindOrNull()

        // Then
        assertEquals(null, kind)
    }

    @Test
    fun `GIVEN the paywall from every source WHEN getting its kind THEN each is the paywall`() {
        // Given
        val routes = PaywallEntrySource.entries.map(::PaywallNavRoute)

        // When
        val kinds = routes.map { route -> route.toRouteKindOrNull() }

        // Then
        assertEquals(List<RouteKind?>(routes.size) { RouteKind.Paywall }, kinds)
    }

    @Test
    fun `GIVEN the teaser of every reason WHEN getting its kind THEN each is the Pro limit`() {
        // Given
        val routes = PaywallTeaserReason.entries.map(::PaywallTeaserNavRoute)

        // When
        val kinds = routes.map { route -> route.toRouteKindOrNull() }

        // Then
        assertEquals(List<RouteKind?>(routes.size) { RouteKind.ProLimit }, kinds)
    }

    @Test
    fun `GIVEN the route of a connection trouble WHEN getting its kind THEN is the trouble page`() {
        // Given
        val route = ConnectionTroubleNavRoute(causeName = "SERVER")

        // When
        val kind = route.toRouteKindOrNull()

        // Then
        assertEquals(RouteKind.ConnectionTrouble, kind)
    }
}
