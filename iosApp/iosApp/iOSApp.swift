import SwiftUI
import FirebaseAnalytics
import FirebaseRemoteConfig
import GoogleSignIn
import UserNotifications
import Shared

@main
struct iOSApp: App {
    private let nativeScreenFactory: SwiftUINativeScreenFactory
    /// The menu's language, which the window follows for it as the screens follow theirs.
    @State private var localization = NativeLocalization.current()

    init() {
        AppCheckConfiguration.configureFirebase()
        #if DEBUG
        // An App Store capture's launch sends nothing to Firebase Analytics (docs/store-listing-screenshots.md).
        if StoreScreenshotsRun.current != nil {
            Analytics.setAnalyticsCollectionEnabled(false)
        }
        #endif
        let remoteConfigService = IosRemoteConfigService(remoteConfig: RemoteConfig.remoteConfig())
        let analyticsService = IosAnalyticsService()
        let crashReporter = IosCrashReporter()
        let reviewRequester = StoreKitReviewRequester()
        let rewardedAdDataSource = IosRewardedAdDataSource()
        let adsConsentDataSource = IosAdsConsentDataSource()
        nativeScreenFactory = SwiftUINativeScreenFactory()
        let appCheckTokenProvider = FirebaseAppCheckTokenProvider()
        let bibleDownloadLiveActivity = BibleDownloadLiveActivity()
        let episodeDownloadLiveActivity = EpisodeDownloadLiveActivity()
        DownloadActionHandler.install()
        LegacyBibleDownloadSession.cancelLeftoverTasks()

        #if DEBUG
        // An App Store capture's launch runs on a database of its own, seeded below (docs/store-listing-screenshots.md).
        let storeScreenshotsRun = StoreScreenshotsRun.current
        if let run = storeScreenshotsRun {
            StoreScreenshots.shared.prepare(
                languageTag: run.languageTag,
                isDark: run.isDark,
                screenCode: run.screenCode,
                picturesDirectory: run.picturesDirectory
            )
        }
        #endif

        // Initialize Koin before any UI so a Bible download cut off by iOS ending the app resumes at launch.
        IosKoinKt.initializeKoinForIos(
            remoteConfigService: remoteConfigService,
            analyticsService: analyticsService,
            crashReporter: crashReporter,
            bibleDownloadLiveActivity: bibleDownloadLiveActivity,
            episodeDownloadLiveActivity: episodeDownloadLiveActivity,
            reviewRequester: reviewRequester,
            rewardedAdDataSource: rewardedAdDataSource,
            adsConsentDataSource: adsConsentDataSource,
            appCheckTokenProvider: appCheckTokenProvider
        )

        // Not in an App Store capture's launch, whose sample reading would stay in the widget after it.
        #if DEBUG
        if storeScreenshotsRun == nil { TodayWidgetPublisher.start() }
        #else
        TodayWidgetPublisher.start()
        #endif

        dlog("Koin initialized", tag: "INIT")

        #if DEBUG
        if storeScreenshotsRun != nil {
            StoreScreenshots.shared.seedAndOpen()
        } else {
            TestAccountLaunch.signInIfAsked()
        }
        #endif

        // Allow notifications to appear while app is in foreground
        UNUserNotificationCenter.current().delegate = NotificationDelegate.shared
    }

    var body: some Scene {
        WindowGroup {
            ContentView(nativeScreenFactory: nativeScreenFactory)
            .hidingStatusBarForStoreScreenshots()
            .followingAppLanguage($localization)
            .onOpenURL { url in
                // The Google sign-in the login sheet starts comes back through the app's Google URL scheme.
                if GIDSignIn.sharedInstance.handle(url) { return }
                // An episode's share link (https://www.bibleplanner.app/e/...), a universal link: Kotlin opens it.
                if url.scheme?.lowercased() == "https", EpisodeShareLinksKt.openEpisodeShareLink(url: url.absoluteString) { return }
                guard url.scheme == "bibleplanner" else { return }
                // A tap on the widget with the day's reading.
                if TodayWidgetPublisher.open(url) { return }
                // A tap on a download's Live Activity.
                guard url.host == "navigate" else { return }
                let path = url.pathComponents.filter { $0 != "/" }
                if path.first == "bible-versions" {
                    NotificationTapRouter.shared.routeToBibleVersions(notificationId: nil)
                } else if path.first == "episode-download", path.count == 2 {
                    DownloadActions.shared.openEpisode(downloadId: path[1])
                }
            }
        }
        .commands { EpisodePlayerCommands(localization: localization) }
    }
}

private extension View {
    /// The App Store frames draw their own status bar over the capture, so a capture's launch hides the app's.
    @ViewBuilder
    func hidingStatusBarForStoreScreenshots() -> some View {
        #if DEBUG
        if StoreScreenshotsRun.current != nil {
            // Hiding it takes the iPad's 24 points of status bar out of the safe area, which the frame's status bar
            // needs, so the iPad gets them back; an iPhone keeps its sensor housing's inset either way.
            statusBarHidden(true)
                .safeAreaPadding(.top, UIDevice.current.userInterfaceIdiom == .pad ? 24 : 0)
        } else {
            self
        }
        #else
        self
        #endif
    }
}
