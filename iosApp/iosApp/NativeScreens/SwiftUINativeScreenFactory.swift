import Shared

/// Builds the screens Kotlin draws in SwiftUI; each one owns its ViewModel through a `ViewModelHolder`.
final class SwiftUINativeScreenFactory: NativeScreenFactory {
    func createReadingPlanScreen() -> any NativeScreen {
        ReadingPlanScreens.readingPlan()
    }

    func createBooksScreen() -> any NativeScreen {
        BooksScreens.books()
    }

    func createEpisodesScreen() -> any NativeScreen {
        EpisodesScreens.episodes()
    }

    func createEpisodeSeriesScreen(route: EpisodeSeriesNavRoute) -> any NativeScreen {
        EpisodesScreens.series(route: route)
    }

    func createEpisodePlayerScreen(route: EpisodePlayerNavRoute) -> any NativeScreen {
        EpisodesScreens.player(route: route)
    }

    func createDayScreen(route: DayNavRoute) -> any NativeScreen {
        DayScreens.day(route: route)
    }

    func createReadScreen(route: ReadNavRoute, host: NativeHeightHost) -> any NativeWideLayoutScreen {
        SwiftUIReadScreen(route: route, host: host)
    }

    func createListeningPlayerScreen() -> any NativeListeningPlayerScreen {
        SwiftUIListeningPlayerScreen()
    }

    func createProfileScreen() -> any NativeScreen {
        ProfileScreens.profile()
    }

    func createThemeSelectionScreen() -> any NativeSheetScreen {
        PreferencesScreens.themeSelection()
    }

    func createAppLanguageScreen() -> any NativeSheetScreen {
        PreferencesScreens.appLanguage()
    }

    func createContactSupportScreen() -> any NativeScreen {
        ContactSupportScreens.contactSupport()
    }

    func createLoginScreen(route: LoginNavRoute) -> any NativeSheetScreen {
        LoginScreens.login(route: route)
    }

    func createLoginWarningScreen(route: LoginWarningNavRoute) -> any NativeSheetScreen {
        LoginScreens.loginWarning(route: route)
    }

    func createConnectionTroubleScreen(route: ConnectionTroubleNavRoute) -> any NativeSheetScreen {
        ConnectionScreens.trouble(route: route)
    }

    func createLoginSyncNudgeScreen() -> any NativeSheetScreen {
        LoginScreens.loginSyncNudge()
    }

    func createPaymentFailedScreen(route: PaymentFailedNavRoute) -> any NativeSheetScreen {
        ProScreens.paymentFailed(route: route)
    }

    func createNotificationPermissionScreen() -> any NativeSheetScreen {
        NotificationPermissionScreens.notificationPermission()
    }

    func createBibleVersionScreen() -> any NativeScreen {
        BibleVersionScreens.bibleVersion()
    }

    func createPendingBibleUpdatesScreen() -> any NativeSheetScreen {
        BibleVersionScreens.pendingUpdates()
    }

    func createEditPlanStartDateScreen() -> any NativeSheetScreen {
        PlanStartDateScreens.planStartDate()
    }

    func createReadingReminderScreen() -> any NativeSheetScreen {
        ReadingReminderScreens.readingReminder()
    }

    func createStudySuggestionScreen() -> any NativeSheetScreen {
        StudySuggestionScreens.studySuggestion()
    }

    func createPaywallScreen(route: PaywallNavRoute) -> any NativeScreen {
        ProScreens.paywall(route: route)
    }

    func createPaywallTeaserScreen(route: PaywallTeaserNavRoute) -> any NativeSheetScreen {
        ProScreens.paywallTeaser(route: route)
    }

    func createReportAiContentScreen(route: ReportAiContentNavRoute) -> any NativeSheetScreen {
        ReportScreens.report(route: route)
    }

    func createStudyUnlockScreen(route: StudyUnlockNavRoute) -> any NativeSheetScreen {
        ProScreens.studyUnlock(route: route)
    }

    func createAddNotesFreeWarningScreen(route: AddNotesFreeWarningNavRoute) -> any NativeSheetScreen {
        ProScreens.addNotesFreeWarning(route: route)
    }

    func createCongratsScreen() -> any NativeSheetScreen {
        ProScreens.congrats()
    }

    func createSubscriptionDetailsScreen() -> any NativeSheetScreen {
        ProScreens.subscriptionDetails()
    }

    func createDonationScreen() -> any NativeSheetScreen {
        DonationScreens.donation()
    }

    func createPixQrScreen() -> any NativeSheetScreen {
        DonationScreens.pixQr()
    }

    func createMobileAppScreen() -> any NativeSheetScreen {
        MobileAppScreens.mobileApp()
    }

    func createConnectWatchScreen() -> any NativeSheetScreen {
        ConnectWatchScreens.connectWatch()
    }

    func createAccountDetailsScreen() -> any NativeSheetScreen {
        AccountScreens.accountDetails()
    }

    func createRenameDeviceScreen(route: RenameDeviceNavRoute) -> any NativeSheetScreen {
        AccountScreens.renameDevice(route: route)
    }

    func createEditProfileScreen() -> any NativeSheetScreen {
        AccountScreens.editProfile()
    }

    func createEditNameScreen() -> any NativeSheetScreen {
        AccountScreens.editName()
    }

    func createEditPhotoSourceScreen() -> any NativeSheetScreen {
        AccountScreens.editPhotoSource()
    }

    func createLogoutScreen() -> any NativeSheetScreen {
        AccountScreens.logout()
    }

    func createDeleteAccountScreen() -> any NativeSheetScreen {
        AccountScreens.deleteAccount()
    }

    func createDeleteProgressScreen() -> any NativeSheetScreen {
        AccountScreens.deleteProgress()
    }

    func createVerseSelectionScreen(host: NativeHeightHost) -> any NativeVerseSelectionScreen {
        VerseScreens.selection(host: host)
    }

    func createDeleteHighlightColorScreen(route: DeleteHighlightColorNavRoute) -> any NativeSheetScreen {
        VerseScreens.deleteHighlightColor(route: route)
    }

    func createDeleteNotesScreen(route: DeleteNotesRoute) -> any NativeSheetScreen {
        DayDialogScreens.deleteNotes(route: route)
    }

    func createDeleteVersionScreen(route: DeleteVersionNavRoute) -> any NativeSheetScreen {
        BibleVersionScreens.deleteVersion(route: route)
    }

    func createShareVerseScreen(route: ShareVerseNavRoute) -> any NativeSheetScreen {
        VerseScreens.shareVerse(route: route)
    }

    func createShareVerseImageScreen(route: ShareVerseImageNavRoute) -> any NativeSheetScreen {
        VerseScreens.shareVerseImage(route: route)
    }

    func createCropPhotoScreen(route: CropPhotoNavRoute) -> any NativeScreen {
        AccountScreens.cropPhoto(route: route)
    }

    func createExpandedPhotoScreen() -> any NativeSheetScreen {
        AccountScreens.expandedPhoto()
    }

    func createReaderAppearanceScreen() -> any NativeReaderAppearanceScreen {
        SwiftUIReaderAppearanceScreen()
    }

    func createBookDetailsScreen(route: BookDetailsNavRoute) -> any NativeScreen {
        SwiftUIBookDetailsScreen(route: route)
    }

    func createBookFinaleScreen(route: BookFinaleNavRoute) -> any NativeSheetScreen {
        BookFinaleScreens.bookFinale(route: route)
    }

    func createDayReadingCompleteScreen(route: DayReadingCompleteNavRoute) -> any NativeSheetScreen {
        DayReadingCompleteScreens.dayReadingComplete(route: route)
    }

    func createInAppUpdateScreen(route: InAppUpdateNavRoute) -> any NativeSheetScreen {
        InAppUpdateScreens.inAppUpdate(route: route)
    }

    func createAnnotationsScreen() -> any NativeScreen {
        SwiftUIAnnotationsScreen()
    }

    func createReleaseNotesScreen() -> any NativeScreen {
        SwiftUIReleaseNotesScreen()
    }

    func createLegalDocumentScreen(route: LegalDocumentNavRoute) -> any NativeScreen {
        SwiftUILegalDocumentScreen(route: route)
    }

    func createVerseNoteScreen(route: VerseNoteNavRoute) -> any NativeSheetScreen {
        VerseNoteScreens.verseNote(route: route)
    }

    func createChapterStudyScreen(route: ChapterStudyNavRoute, isWide: Bool) -> any NativeWideLayoutScreen {
        StudyScreens.chapterStudy(route: route, isWide: isWide)
    }

    func createDayStudyScreen(route: DayStudyNavRoute) -> any NativeScreen {
        StudyScreens.dayStudy(route: route)
    }

    func createDayStudyBackgroundGenerationScreen(host: NativeOverlayCardHost) -> any NativeScreen {
        SwiftUIDayStudyBackgroundGenerationScreen(host: host)
    }

    func createListeningMiniPlayerScreen(host: NativeOverlayCardHost) -> any NativeScreen {
        SwiftUIListeningMiniPlayerScreen(host: host)
    }

    func createChatScreen(route: ChatNavRoute, host: NativeHeightHost) -> any NativeScreen {
        SwiftUIChatScreen(route: route, host: host)
    }
}
