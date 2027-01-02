package com.quare.bibleplanner.nativeui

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
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ReportAiContentNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute

/*
 * Why: implemented in Swift, one function per screen drawn in SwiftUI, so Kotlin decides where each one shows and
 * Swift fails to compile when it misses one.
 */
interface NativeScreenFactory {
    fun createReadingPlanScreen(): NativeScreen

    fun createBooksScreen(): NativeScreen

    fun createEpisodesScreen(): NativeScreen

    fun createEpisodeSeriesScreen(route: EpisodeSeriesNavRoute): NativeScreen

    fun createEpisodePlayerScreen(route: EpisodePlayerNavRoute): NativeScreen

    fun createDayScreen(route: DayNavRoute): NativeScreen

    // Why: the reader opens the chapter study beside itself by the root's width, which it gets as it is built.
    fun createReadScreen(
        route: ReadNavRoute,
        host: NativeHeightHost,
    ): NativeWideLayoutScreen

    fun createListeningPlayerScreen(): NativeListeningPlayerScreen

    fun createProfileScreen(): NativeScreen

    fun createThemeSelectionScreen(): NativeSheetScreen

    fun createAppLanguageScreen(): NativeSheetScreen

    fun createLoginScreen(route: LoginNavRoute): NativeSheetScreen

    fun createLoginWarningScreen(route: LoginWarningNavRoute): NativeSheetScreen

    fun createLoginSyncNudgeScreen(): NativeSheetScreen

    fun createPaymentFailedScreen(route: PaymentFailedNavRoute): NativeSheetScreen

    fun createConnectionTroubleScreen(route: ConnectionTroubleNavRoute): NativeSheetScreen

    fun createNotificationPermissionScreen(): NativeSheetScreen

    // Why: a page on narrow windows and a dialog on wide ones, as the day is (`NativeRootScreens.isOverlay`).
    fun createBibleVersionScreen(): NativeScreen

    // Why: a page on narrow windows and a dialog on wide ones too.
    fun createContactSupportScreen(): NativeScreen

    fun createPendingBibleUpdatesScreen(): NativeSheetScreen

    fun createEditPlanStartDateScreen(): NativeSheetScreen

    fun createReadingReminderScreen(): NativeSheetScreen

    fun createStudySuggestionScreen(): NativeSheetScreen

    fun createPaywallScreen(route: PaywallNavRoute): NativeScreen

    fun createPaywallTeaserScreen(route: PaywallTeaserNavRoute): NativeSheetScreen

    fun createReportAiContentScreen(route: ReportAiContentNavRoute): NativeSheetScreen

    fun createStudyUnlockScreen(route: StudyUnlockNavRoute): NativeSheetScreen

    fun createAddNotesFreeWarningScreen(route: AddNotesFreeWarningNavRoute): NativeSheetScreen

    fun createCongratsScreen(): NativeSheetScreen

    fun createSubscriptionDetailsScreen(): NativeSheetScreen

    fun createDonationScreen(): NativeSheetScreen

    fun createPixQrScreen(): NativeSheetScreen

    fun createMobileAppScreen(): NativeSheetScreen

    fun createConnectWatchScreen(): NativeSheetScreen

    fun createAccountDetailsScreen(): NativeSheetScreen

    fun createRenameDeviceScreen(route: RenameDeviceNavRoute): NativeSheetScreen

    fun createEditProfileScreen(): NativeSheetScreen

    fun createEditNameScreen(): NativeSheetScreen

    fun createEditPhotoSourceScreen(): NativeSheetScreen

    fun createLogoutScreen(): NativeSheetScreen

    fun createDeleteAccountScreen(): NativeSheetScreen

    fun createDeleteProgressScreen(): NativeSheetScreen

    fun createVerseSelectionScreen(host: NativeHeightHost): NativeVerseSelectionScreen

    fun createDeleteHighlightColorScreen(route: DeleteHighlightColorNavRoute): NativeSheetScreen

    fun createDeleteNotesScreen(route: DeleteNotesRoute): NativeSheetScreen

    fun createDeleteVersionScreen(route: DeleteVersionNavRoute): NativeSheetScreen

    fun createShareVerseScreen(route: ShareVerseNavRoute): NativeSheetScreen

    fun createShareVerseImageScreen(route: ShareVerseImageNavRoute): NativeSheetScreen

    fun createCropPhotoScreen(route: CropPhotoNavRoute): NativeScreen

    fun createExpandedPhotoScreen(): NativeSheetScreen

    fun createReaderAppearanceScreen(): NativeReaderAppearanceScreen

    fun createBookDetailsScreen(route: BookDetailsNavRoute): NativeScreen

    fun createBookFinaleScreen(route: BookFinaleNavRoute): NativeSheetScreen

    fun createDayReadingCompleteScreen(route: DayReadingCompleteNavRoute): NativeSheetScreen

    fun createInAppUpdateScreen(route: InAppUpdateNavRoute): NativeSheetScreen

    fun createAnnotationsScreen(): NativeScreen

    fun createReleaseNotesScreen(): NativeScreen

    fun createLegalDocumentScreen(route: LegalDocumentNavRoute): NativeScreen

    fun createVerseNoteScreen(route: VerseNoteNavRoute): NativeSheetScreen

    fun createChapterStudyScreen(
        route: ChapterStudyNavRoute,
        isWide: Boolean,
    ): NativeWideLayoutScreen

    fun createDayStudyScreen(route: DayStudyNavRoute): NativeScreen

    fun createDayStudyBackgroundGenerationScreen(host: NativeOverlayCardHost): NativeScreen

    fun createListeningMiniPlayerScreen(host: NativeOverlayCardHost): NativeScreen

    fun createChatScreen(
        route: ChatNavRoute,
        host: NativeHeightHost,
    ): NativeScreen
}
