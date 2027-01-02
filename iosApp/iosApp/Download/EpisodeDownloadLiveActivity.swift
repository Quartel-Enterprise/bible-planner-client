import Foundation
import Shared

/// Mirrors the episodes' downloads in their Live Activities.
final class EpisodeDownloadLiveActivity: IosEpisodeDownloadLiveActivity {
    private let tracker = DownloadActivityTracker<EpisodeDownloadAttributes> { attributes, localization in
        // The book is named here, and not in the attributes, as they can't follow a change of the app's language.
        NativeBookNames.shared.readBookName(bookId: attributes.bookId).map { bookName in
            EpisodesText(localization: localization)
                .episodeOfBook(bookName, number: Int32(attributes.episodeNumber))
        }
    }

    func showProgress(episode: IosEpisodeDownloadModel, progress: Float) {
        tracker.show(
            EpisodeDownloadAttributes(
                downloadId: episode.downloadId,
                bookId: episode.bookId,
                episodeNumber: Int(episode.episodeNumber),
                title: episode.title
            ),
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
