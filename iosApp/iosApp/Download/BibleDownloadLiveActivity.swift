import Foundation
import Shared

/// Mirrors the Bible versions' downloads in their Live Activities.
final class BibleDownloadLiveActivity: DownloadLiveActivity, IosBibleDownloadLiveActivity {
    private let tracker: DownloadActivityTracker<BibleDownloadAttributes>

    init() {
        tracker = DownloadActivityTracker()
        super.init(ending: tracker)
    }

    func showProgress(versionId: String, versionName: String, progress: Float) {
        tracker.show(
            BibleDownloadAttributes(versionId: versionId, versionName: versionName),
            progress: Double(progress),
            isStarting: true
        )
    }
}
