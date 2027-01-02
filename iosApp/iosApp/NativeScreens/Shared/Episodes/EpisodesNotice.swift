import Shared
import SwiftUI

/// The notices every episodes surface shows on the root's snackbar, as Android does.
enum EpisodesNotice {
    static func showPlaybackFailure() {
        let strings = EpisodesText(localization: NativeLocalization.current())
        NativeSnackbar.shared.show(text: strings.text("playback_failed"), isDismissible: true)
    }

    /// Within this long of the last one, a download failure is the same one again.
    private static let sameFailureWindow: TimeInterval = 2
    /// The player and the series under it both hear a download fail; only the first one tells the person.
    nonisolated(unsafe) private static var lastDownloadFailure: Date?

    /// An alert instead while the downloads sheet is open, since the root's snackbar would sit under it.
    static func showDownloadFailure(isNoStorage: Bool) {
        let now = Date()
        if let last = lastDownloadFailure, now.timeIntervalSince(last) < sameFailureWindow { return }
        lastDownloadFailure = now
        let strings = EpisodesText(localization: NativeLocalization.current())
        NativeMessage.show(
            strings.downloadFailure(isNoStorage: isNoStorage),
            isDismissible: true,
            buttonTitle: strings.text("ok"),
            besides: nil
        )
    }
}
