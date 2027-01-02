import Foundation
import Shared

/// Mirrors the Bible versions' downloads in their Live Activities.
final class BibleDownloadLiveActivity: IosBibleDownloadLiveActivity {
    private let tracker = DownloadActivityTracker<BibleDownloadAttributes>()

    func showProgress(versionId: String, versionName: String, progress: Float) {
        tracker.show(
            BibleDownloadAttributes(versionId: versionId, versionName: versionName),
            progress: Double(progress)
        )
    }

    func showPaused(downloadId: String, onShown: @escaping () -> Void) {
        tracker.pause(downloadId, completion: onShown)
    }

    func showResult(downloadId: String, isSuccess: Bool, isKept: Bool, onShown: @escaping () -> Void) {
        tracker.finish(downloadId, isSuccess: isSuccess, isKept: isKept, completion: onShown)
    }

    func dismiss(downloadId: String, onShown: @escaping () -> Void) {
        tracker.dismiss(downloadId, completion: onShown)
    }

    func keepOnly(downloadIds: [String]) {
        tracker.keepOnly(downloadIds)
    }
}
