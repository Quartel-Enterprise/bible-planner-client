import FirebaseAnalytics
import FirebaseRemoteConfig
import Shared
import SwiftUI
import UserNotifications

/// The native Mac app: the iOS app's SwiftUI screens and root, over the Shared framework built for macOS. Crash reports,
/// events and feature flags go through Firebase Crashlytics, Analytics and Remote Config with the iOS app's
/// `IosCrashReporter`, `IosAnalyticsService` and `IosRemoteConfigService`; purchases go through RevenueCat's Apple SDK
/// (`RevenueCatMacStoreBilling`), since its Kotlin SDK has no Mac version; AdMob has no Mac version: Kotlin binds its
/// desktop fallback (`initializeKoinForMacos`), and the screens hide what can't work here.
@main
struct MacApp: App {
    @NSApplicationDelegateAdaptor(MacAppDelegate.self) private var appDelegate
    private let nativeScreenFactory: SwiftUINativeScreenFactory
    /// The menu's language, which the window follows for it as the screens follow theirs.
    @State private var localization = NativeLocalization.current()

    init() {
        #if DEBUG
        // An App Store capture's launch (capture-mac.sh) runs on a database of its own, seeded below, with Firebase
        // left off so it sends nothing (docs/store-listing-screenshots.md).
        let storeScreenshotsRun = StoreScreenshotsRun.current
        if let run = storeScreenshotsRun {
            StoreScreenshots.shared.prepare(
                languageTag: run.languageTag,
                isDark: run.isDark,
                screenCode: run.screenCode,
                picturesDirectory: run.picturesDirectory
            )
        }
        let firebase = storeScreenshotsRun == nil ? MacApp.configureFirebase() : nil
        #else
        let firebase = MacApp.configureFirebase()
        #endif
        // Before any window, so the screens find their ViewModels.
        MacosKoinKt.initializeKoinForMacos(
            reviewRequester: StoreKitReviewRequester(),
            macStoreBilling: RevenueCatMacStoreBilling(),
            crashReporter: firebase?.crashReporter,
            analyticsService: firebase?.analyticsService,
            remoteConfigDataSource: firebase?.remoteConfigService,
            appCheckTokenProvider: firebase?.appCheckTokenProvider
        )
        #if DEBUG
        if storeScreenshotsRun != nil {
            StoreScreenshots.shared.seedAndOpen()
            StoreScreenshotsRun.openWindowIfLaunchedBehind()
        } else {
            TestAccountLaunch.signInIfAsked()
        }
        #endif
        nativeScreenFactory = SwiftUINativeScreenFactory()
        MacApp.zoomInWithTheEqualsKey()
        // A download's notification shows while the app is in front too, and a tap opens the Bible versions.
        UNUserNotificationCenter.current().delegate = NotificationDelegate.shared
    }

    /// The menu's ⌘+ only matches with Shift held, while Mac users zoom in with ⌘ and the key that carries both signs,
    /// so ⌘= asks for larger cards too.
    private static func zoomInWithTheEqualsKey() {
        NSEvent.addLocalMonitorForEvents(matching: .keyDown) { event in
            let modifiers = event.modifierFlags.intersection([.command, .shift, .option, .control])
            guard modifiers == .command, event.charactersIgnoringModifiers == "=" else { return event }
            NotificationCenter.default.post(name: .booksGridLargerCards, object: nil)
            return nil
        }
    }

    /// Firebase is configured from the gitignored GoogleService-Info.plist, which only a machine set up for the Mac's
    /// Firebase app has. Without it, as in a fresh checkout, the app runs with crash reporting and analytics off, and
    /// remote config read from the Supabase proxy, instead of failing in `FirebaseApp.configure()`.
    private static func configureFirebase() -> FirebaseServices? {
        guard AppCheckConfiguration.configureFirebaseIfRegistered() else { return nil }
        // So reports can tell Mac users apart from iOS ones, under the property the desktop app sends as "desktop".
        Analytics.setUserProperty("macos", forName: "platform")
        return FirebaseServices(
            crashReporter: IosCrashReporter(),
            analyticsService: IosAnalyticsService(),
            remoteConfigService: IosRemoteConfigService(remoteConfig: RemoteConfig.remoteConfig()),
            appCheckTokenProvider: FirebaseAppCheckTokenProvider()
        )
    }

    var body: some Scene {
        // One window: each root hosts the shared back stack (`NativeRootNavigation`), which only one host per process
        // may follow, so a second window (File > New Window) would apply every navigation command twice.
        Window(Text(verbatim: "Bible Planner"), id: "main") {
            NativeRootView(nativeScreenFactory: nativeScreenFactory)
                .modifier(WindowMinimumSize())
                .followingAppLanguage($localization)
                .sizingWindowForStoreScreenshots()
                .reopeningForEpisodeShareLinks()
        }
        .commands {
            CommandGroup(before: .sidebar) {
                Button {
                    NotificationCenter.default.post(name: .nativeRootGoBack, object: nil)
                } label: {
                    Label(localization.text("back", table: "Read"), systemImage: "chevron.backward")
                }
                .keyboardShortcut("[", modifiers: .command)
                // The books grid's density, which the Books tab applies while it is on screen.
                Button {
                    NotificationCenter.default.post(name: .booksGridLargerCards, object: nil)
                } label: {
                    Label(localization.text("grid_larger_cards", table: "Books"), systemImage: "plus.magnifyingglass")
                }
                .keyboardShortcut("+", modifiers: .command)
                Button {
                    NotificationCenter.default.post(name: .booksGridSmallerCards, object: nil)
                } label: {
                    Label(localization.text("grid_smaller_cards", table: "Books"), systemImage: "minus.magnifyingglass")
                }
                .keyboardShortcut("-", modifiers: .command)
            }
            EpisodePlayerCommands(localization: localization)
        }
    }
}

/// The Firebase services the Mac app hands Kotlin, which exist only once Firebase is configured.
private struct FirebaseServices {
    let crashReporter: IosCrashReporter
    let analyticsService: IosAnalyticsService
    let remoteConfigService: IosRemoteConfigService
    let appCheckTokenProvider: FirebaseAppCheckTokenProvider
}

/// The smallest window: a page as narrow as a large iPhone's screen, and beside it the tabs' sidebar while it shows.
private struct WindowMinimumSize: ViewModifier {
    private let pageWidth: CGFloat = 420
    private let height: CGFloat = 560

    func body(content: Content) -> some View {
        content.frame(minWidth: pageWidth + RootSidebar.shared.width, minHeight: height)
    }
}

private extension View {
    /// An App Store capture's window is always the same size, alone on the desktop (StoreScreenshotsRun.sizeWindow).
    @ViewBuilder
    func sizingWindowForStoreScreenshots() -> some View {
        #if DEBUG
        onAppear { StoreScreenshotsRun.sizeWindow() }
        #else
        self
        #endif
    }
}

/// An episode's share link (https://www.bibleplanner.app/e/...), a universal link, reaches the app here rather than through
/// a view's `onOpenURL`, which only runs while the window is open: the app keeps running with its window closed. Kotlin
/// opens the episode, and the window comes back to show it.
final class MacAppDelegate: NSObject, NSApplicationDelegate {
    /// The main window's `openWindow`, kept by the window when it shows, to reopen it after it was closed.
    static var openMainWindow: (() -> Void)?

    func application(_ application: NSApplication, open urls: [URL]) {
        urls.forEach { url in MacAppDelegate.openEpisodeShareLink(url) }
    }

    func application(
        _ application: NSApplication,
        continue userActivity: NSUserActivity,
        restorationHandler: @escaping ([any NSUserActivityRestoring]) -> Void
    ) -> Bool {
        guard userActivity.activityType == NSUserActivityTypeBrowsingWeb, let url = userActivity.webpageURL else {
            return false
        }
        return MacAppDelegate.openEpisodeShareLink(url)
    }

    /// The app quits as soon as its window closes, and what the person typed last is only saved then.
    func applicationShouldTerminate(_ sender: NSApplication) -> NSApplication.TerminateReply {
        NotificationCenter.default.post(name: .macAppWillQuit, object: nil)
        ReadingReminderChanges.shared.whenSaved {
            sender.reply(toApplicationShouldTerminate: true)
        }
        return .terminateLater
    }

    @discardableResult
    private static func openEpisodeShareLink(_ url: URL) -> Bool {
        guard url.scheme?.lowercased() == "https",
              EpisodeShareLinksKt.openEpisodeShareLink(url: url.absoluteString) else { return false }
        showMainWindow()
        return true
    }

    /// Brings the app forward, with its window back if it is in the Dock or was closed.
    static func showMainWindow() {
        if !NSApp.windows.contains(where: { window in window.isVisible && window.canBecomeMain }) { openMainWindow?() }
        NSApp.activate(ignoringOtherApps: true)
    }
}

private struct EpisodeShareLinkWindowReopener: ViewModifier {
    @Environment(\.openWindow) private var openWindow

    func body(content: Content) -> some View {
        content.onAppear {
            MacAppDelegate.openMainWindow = { openWindow(id: "main") }
        }
    }
}

private extension View {
    /// Keeps the way to reopen the main window for a share link or a reading reminder pressed while it is closed.
    func reopeningForEpisodeShareLinks() -> some View {
        modifier(EpisodeShareLinkWindowReopener())
    }
}

extension Notification.Name {
    /// Posted before the Mac app quits, for a screen to save what was typed and not saved yet.
    static let macAppWillQuit = Notification.Name("MacAppWillQuit")
}
