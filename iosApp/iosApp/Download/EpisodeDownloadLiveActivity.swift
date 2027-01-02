import Foundation
import Shared

/// Mirrors the episodes' downloads in their Live Activities.
final class EpisodeDownloadLiveActivity: DownloadLiveActivity, IosEpisodeDownloadLiveActivity {
    private let tracker: DownloadActivityTracker<EpisodeDownloadAttributes>

    init() {
        tracker = DownloadActivityTracker { attributes, localization in
            // The book is named here, and not in the attributes, as they can't follow a change of the app's language.
            NativeBookNames.shared.readBookName(bookId: attributes.bookId).map { bookName in
                EpisodesText(localization: localization)
                    .episodeOfBook(bookName, number: Int32(attributes.episodeNumber))
            }
        }
        super.init(ending: tracker)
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
}
