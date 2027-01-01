#if DEBUG
import Foundation
import WatchShared

/// The launch of a capture (scripts/store-screenshots/capture-watch.sh), for the App Store's listing and the README's image:
/// with `-StoreScreenshotsLanguage <tag>`, which a person never passes, the app opens on the sample reading, with no
/// account and no network, on the screen `-StoreScreenshotsScreen <code>` names, or on Today. Compiled out of a release
/// build, whose framework has no sample reading either.
struct WatchStoreScreenshotsRun {
    enum Screen: String {
        case today
        case reader
        case listening
        case dayComplete = "day_complete"
        case episodes
        case episodePlayer = "episode_player"
    }

    let languageTag: String
    let screen: Screen
    /// The folder scripts/store-screenshots/prepare-pictures.mjs writes.
    let picturesDirectory: String?

    static let current: WatchStoreScreenshotsRun? = {
        let defaults = UserDefaults.standard
        guard let languageTag = defaults.string(forKey: "StoreScreenshotsLanguage") else { return nil }
        let code = defaults.string(forKey: "StoreScreenshotsScreen") ?? Screen.today.rawValue
        guard let screen = Screen(rawValue: code) else { fatalError("-StoreScreenshotsScreen has no \(code)") }
        return WatchStoreScreenshotsRun(
            languageTag: languageTag,
            screen: screen,
            picturesDirectory: defaults.string(forKey: "StoreScreenshotsPictures")
        )
    }()

    /// Only Today reads the database: the other screens are drawn over their states.
    func start() {
        guard screen == .today else { return }
        do {
            try WatchStoreScreenshots.shared.start()
        } catch {
            fatalError("Couldn't seed the sample reading: \(error)")
        }
    }

    /// Tells the script that the launch screen is over, since a still launch screen looks like one that settled.
    static func markReady() {
        let file = FileManager.default.temporaryDirectory.appending(path: "store-screenshot-ready")
        FileManager.default.createFile(atPath: file.path, contents: nil)
    }
}
#endif
