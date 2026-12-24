#if DEBUG
import Foundation
import WatchShared

/// The launch of the README image's capture (scripts/readme-hero/capture-watch.sh): with `-StoreScreenshotsLanguage`,
/// which a person never passes, the app opens on the sample reading, with no account and no network. Compiled out of a
/// release build, whose framework has no sample reading either.
enum WatchStoreScreenshotsRun {
    static let isRequested = UserDefaults.standard.string(forKey: "StoreScreenshotsLanguage") != nil

    static func start() {
        do {
            try WatchStoreScreenshots.shared.start()
        } catch {
            fatalError("Couldn't seed the sample reading: \(error)")
        }
    }
}
#endif
