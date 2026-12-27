package com.quare.bibleplanner.windows.bridge.screen.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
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
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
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

// Why: the routes the Windows app draws. Each one crosses by its name.
internal enum class RouteKind {
    Main,
    Day,
    BookDetails,
    Reader,
    BibleVersions,
    Annotations,
    ShareVerseImage,
    ReaderAppearance,
    VerseSelection,
    VerseNote,
    ShareVerse,
    DeleteVersion,
    PendingBibleUpdates,
    DeleteNotes,
    EditPlanStartDate,
    DeleteAllProgress,
    AddNotesFreeWarning,
    Theme,
    Language,
    Login,
    LoginWarning,
    LoginNudge,
    Logout,
    AccountDetails,
    RenameDevice,
    DeleteAccount,
    EditProfile,
    EditName,
    PhotoSource,
    CropPhoto,
    DayStudy,
    ChapterStudy,
    ProLimit,
    Chat,
    Completion,
    StudySuggestion,
    Player,
    ReleaseNotes,
    Legal,
    Support,
    Watch,
    MobileApp,
    ReadingReminder,
    Series,
    Paywall,
    Congrats,
    Subscription,
    Donation,
    PixQr,
    EpisodePlayer,
    ExpandedPhoto,
}

// Why: the custom colors and the card's own style, which the others offer, aren't in this app yet.
private val PaywallTeaserReason.hasScreen: Boolean
    get() = when (this) {
        PaywallTeaserReason.CHAPTER_STUDY_LIMIT,
        PaywallTeaserReason.CHAPTER_LISTENING_LIMIT,
        PaywallTeaserReason.CHAPTER_LISTENING_FREE_LIMIT,
        PaywallTeaserReason.CHAPTER_LISTENING_PRO_ONLY,
        -> true

        PaywallTeaserReason.HIGHLIGHT_CUSTOM_COLOR,
        PaywallTeaserReason.SHARE_IMAGE_STYLE,
        -> false
    }

internal fun NavKey.toRouteKindOrNull(): RouteKind? = when (this) {
    is MainNavRoute -> RouteKind.Main
    is DayNavRoute -> RouteKind.Day
    is BookDetailsNavRoute -> RouteKind.BookDetails
    is ReadNavRoute -> RouteKind.Reader
    is BibleVersionSelectorRoute -> RouteKind.BibleVersions
    is AnnotationsNavRoute -> RouteKind.Annotations
    is ShareVerseImageNavRoute -> RouteKind.ShareVerseImage
    is ReaderAppearanceNavRoute -> RouteKind.ReaderAppearance
    is VerseSelectionNavRoute -> RouteKind.VerseSelection
    is VerseNoteNavRoute -> RouteKind.VerseNote
    is ShareVerseNavRoute -> RouteKind.ShareVerse
    is DeleteVersionNavRoute -> RouteKind.DeleteVersion
    is PendingBibleUpdatesNavRoute -> RouteKind.PendingBibleUpdates
    is DeleteNotesRoute -> RouteKind.DeleteNotes
    is EditPlanStartDateNavRoute -> RouteKind.EditPlanStartDate
    is DeleteAllProgressNavRoute -> RouteKind.DeleteAllProgress
    is AddNotesFreeWarningNavRoute -> RouteKind.AddNotesFreeWarning
    is ThemeNavRoute -> RouteKind.Theme
    is AppLanguageNavRoute -> RouteKind.Language
    is LoginNavRoute -> RouteKind.Login
    is LoginWarningNavRoute -> RouteKind.LoginWarning
    is LoginSyncNudgeNavRoute -> RouteKind.LoginNudge
    is LogoutNavRoute -> RouteKind.Logout
    is AccountDetailsNavRoute -> RouteKind.AccountDetails
    is RenameDeviceNavRoute -> RouteKind.RenameDevice
    is DeleteAccountNavRoute -> RouteKind.DeleteAccount
    is EditProfileNavRoute -> RouteKind.EditProfile
    is EditNameNavRoute -> RouteKind.EditName
    is EditPhotoSourceNavRoute -> RouteKind.PhotoSource
    is CropPhotoNavRoute -> RouteKind.CropPhoto
    is DayStudyNavRoute -> RouteKind.DayStudy
    is ChapterStudyNavRoute -> RouteKind.ChapterStudy
    is ChatNavRoute -> RouteKind.Chat
    is DayReadingCompleteNavRoute -> RouteKind.Completion
    is StudySuggestionNavRoute -> RouteKind.StudySuggestion
    is PaywallTeaserNavRoute -> RouteKind.ProLimit.takeIf { reason.hasScreen }
    is ChapterListeningPlayerNavRoute -> RouteKind.Player
    is ReleaseNotesNavRoute -> RouteKind.ReleaseNotes
    is LegalDocumentNavRoute -> RouteKind.Legal
    is ContactSupportNavRoute -> RouteKind.Support
    is ConnectWatchNavRoute -> RouteKind.Watch
    is MobileAppNavRoute -> RouteKind.MobileApp
    is ReadingReminderNavRoute -> RouteKind.ReadingReminder
    is EpisodeSeriesNavRoute -> RouteKind.Series
    is EpisodePlayerNavRoute -> RouteKind.EpisodePlayer
    is ExpandedPhotoNavRoute -> RouteKind.ExpandedPhoto
    is PaywallNavRoute -> RouteKind.Paywall
    is CongratsNavRoute -> RouteKind.Congrats
    is SubscriptionDetailsNavRoute -> RouteKind.Subscription
    is DonationNavRoute -> RouteKind.Donation
    is PixQrNavRoute -> RouteKind.PixQr
    else -> null
}
