import Foundation
import Shared

/// What a tracker does to a download known only by its id, whatever its kind.
protocol DownloadActivityEnding {
    func pause(_ id: String, completion: @escaping () -> Void)
    func finish(_ id: String, isSuccess: Bool, isKept: Bool, completion: @escaping () -> Void)
    func dismiss(_ id: String, completion: @escaping () -> Void)
    func keepOnly(_ ids: [String])
}

extension DownloadActivityTracker: DownloadActivityEnding {}

/// What the shared code asks alike of every kind of download's Live Activity. Each kind adds how its progress shows.
class DownloadLiveActivity: IosDownloadLiveActivity {
    private let ending: any DownloadActivityEnding

    init(ending: any DownloadActivityEnding) {
        self.ending = ending
    }

    func showPaused(downloadId: String, onShown: @escaping () -> Void) {
        ending.pause(downloadId, completion: onShown)
    }

    func showResult(downloadId: String, isSuccess: Bool, isKept: Bool, onShown: @escaping () -> Void) {
        ending.finish(downloadId, isSuccess: isSuccess, isKept: isKept, completion: onShown)
    }

    func dismiss(downloadId: String, onShown: @escaping () -> Void) {
        ending.dismiss(downloadId, completion: onShown)
    }

    func keepOnly(downloadIds: [String]) {
        ending.keepOnly(downloadIds)
    }
}
