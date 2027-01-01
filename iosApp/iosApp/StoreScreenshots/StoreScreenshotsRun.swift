#if DEBUG
import Foundation
#if os(macOS)
import AppKit
#endif

/// The App Store captures' launch (docs/store-listing-screenshots.md): the iosAppStoreScreenshots UI test (iOS) or
/// capture-mac.sh (the Mac) starts a Debug build with
/// `-StoreScreenshotsLanguage <tag> -StoreScreenshotsTheme dark|light -StoreScreenshotsScreen <code>
/// -StoreScreenshotsPictures <folder>`, plus `-AppleLanguages` and `-AppleLocale`. The shared code then starts on a database of its own, seeds the sample reading
/// in that language and theme, and opens the screen. Compiled out of a release build, whose framework has no seed
/// either.
struct StoreScreenshotsRun {
    let languageTag: String
    let isDark: Bool
    let screenCode: String?
    /// The folder of the covers and the episodes' pictures, which scripts/store-screenshots/prepare-pictures.mjs writes.
    let picturesDirectory: String?

    /// Set only when the app was launched with `-StoreScreenshotsLanguage`, which a person never does.
    static let current: StoreScreenshotsRun? = {
        let defaults = UserDefaults.standard
        guard let languageTag = defaults.string(forKey: "StoreScreenshotsLanguage") else { return nil }
        let theme = defaults.string(forKey: "StoreScreenshotsTheme")
        precondition(theme == "dark" || theme == "light", "-StoreScreenshotsTheme is dark or light, not \(theme ?? "missing")")
        return StoreScreenshotsRun(
            languageTag: languageTag,
            isDark: theme == "dark",
            screenCode: defaults.string(forKey: "StoreScreenshotsScreen"),
            picturesDirectory: defaults.string(forKey: "StoreScreenshotsPictures")
        )
    }()

    #if os(macOS)
    /// The Mac window's content size in points: 2880x1800 pixels on a Retina display, the largest the Mac App Store
    /// takes, plus the title bar above it in the capture. The art draws it on a 2880x1800 canvas.
    static let windowSize = CGSize(width: 1440, height: 900)

    /// A capture's launch asks itself to reopen, as a click on its Dock icon does, when it has no window on screen a
    /// moment after launching: an app `open` starts behind the others gets no window until it is reopened, and the
    /// system refuses to activate an app the person didn't start. A launch that came forward has its window by then,
    /// and a reopen sent before it shows would open a second one.
    static func openWindowIfLaunchedBehind() {
        guard current != nil else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + launchWindowWait) {
            guard mainWindow == nil else { return }
            let reopen = NSAppleEventDescriptor(
                eventClass: AEEventClass(kCoreEventClass),
                eventID: AEEventID(kAEReopenApplication),
                targetDescriptor: NSAppleEventDescriptor(processIdentifier: ProcessInfo.processInfo.processIdentifier),
                returnID: AEReturnID(kAutoGenerateReturnID),
                transactionID: AETransactionID(kAnyTransactionID)
            )
            _ = try? reopen.sendEvent(options: .noReply, timeout: 1)
        }
    }

    /// How long a launch in front may take to show its window.
    private static let launchWindowWait: TimeInterval = 2

    /// The app's one window, never a panel or one of the menu bar's.
    private static var mainWindow: NSWindow? {
        NSApplication.shared.windows.first { $0.canBecomeMain && $0.isVisible }
    }

    /// Every capture is the same window size, whatever the last run left it at, alone on the desktop: the other apps'
    /// windows are hidden (as ⌥⌘H does, no permission needed). They come back with a click on their Dock icon. The
    /// window's number goes to the app's output, where capture-mac.sh reads it to photograph that window alone.
    ///
    /// An app launched behind the others may run this before its window is on screen: it tries again a moment later,
    /// for as long as capture-mac.sh waits, and takes a window not yet on screen from halfway through, so the script
    /// still has time to photograph it. The window goes to the first Retina screen, since capture-mac.sh refuses a
    /// capture that isn't Retina.
    static func sizeWindow(attemptsLeft: Int = windowAttempts) {
        guard current != nil else { return }
        let takesHiddenWindow = attemptsLeft <= windowAttempts / 2
        let hiddenWindow = takesHiddenWindow ? NSApplication.shared.windows.first(where: \.canBecomeMain) : nil
        guard let window = mainWindow ?? hiddenWindow else {
            if attemptsLeft > 0 {
                DispatchQueue.main.asyncAfter(deadline: .now() + windowAttemptInterval) {
                    sizeWindow(attemptsLeft: attemptsLeft - 1)
                }
            }
            return
        }
        fullScreenExitObserver = NotificationCenter.default.addObserver(
            forName: NSWindow.willExitFullScreenNotification,
            object: window,
            queue: .main
        ) { _ in isLeavingFullScreen = true }
        leaveFullScreen(window, attemptsLeft: fullScreenAttempts)
    }

    /// The system opens the window in full screen when the app in front is in full screen, and leaving it takes a moment.
    /// A request made while the window is still opening is ignored, so it is made again, but never once the window has
    /// begun to leave: that one would send it back.
    private static func leaveFullScreen(_ window: NSWindow, attemptsLeft: Int) {
        guard window.styleMask.contains(.fullScreen) else {
            place(window)
            return
        }
        guard attemptsLeft > 0 else {
            print(fullScreenLine)
            fflush(stdout)
            return
        }
        if !isLeavingFullScreen, attemptsLeft.isMultiple(of: attemptsPerFullScreenRequest) {
            window.toggleFullScreen(nil)
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + windowAttemptInterval) {
            leaveFullScreen(window, attemptsLeft: attemptsLeft - 1)
        }
    }

    private static func place(_ window: NSWindow) {
        NSApplication.shared.hideOtherApplications(nil)
        window.setContentSize(windowSize)
        if let screen = NSScreen.screens.first(where: { $0.backingScaleFactor >= 2 }) ?? NSScreen.screens.first {
            let visible = screen.visibleFrame
            let size = window.frame.size
            // AppKit moves a window whose title bar is under the menu bar, and screencapture -l photographs only the
            // part on screen, so on a screen smaller than the window both would cut the capture.
            let top = min(visible.midY + size.height / 2, visible.maxY)
            let left = max(visible.midX - size.width / 2, visible.minX)
            window.setFrameOrigin(NSPoint(x: left, y: top - size.height))
        } else {
            window.center()
        }
        window.makeKeyAndOrderFront(nil)
        print("\(windowNumberLine) \(window.windowNumber)")
        fflush(stdout)
    }

    private static var isLeavingFullScreen = false
    private static var fullScreenExitObserver: NSObjectProtocol?

    /// How often, and how many times, a launch with no window yet looks for it again: 30 seconds in all. With the time to
    /// leave full screen, it is under capture-mac.sh's WINDOW_TIMEOUT.
    private static let windowAttemptInterval: TimeInterval = 0.2
    /// Not private: a default argument may only read what the function's own callers can.
    static let windowAttempts = 150
    /// Ten seconds to leave full screen, asking for it every two.
    private static let fullScreenAttempts = 50
    private static let attemptsPerFullScreenRequest = 10

    /// What capture-mac.sh looks for in the app's output, followed by the window's number.
    private static let windowNumberLine = "store-screenshots-window"
    /// What it looks for when the window couldn't leave full screen, whose capture would be of another size.
    private static let fullScreenLine = "store-screenshots-full-screen"
    #endif
}
#endif
