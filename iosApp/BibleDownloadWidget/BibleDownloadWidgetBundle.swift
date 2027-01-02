import WidgetKit
import SwiftUI

@main
struct BibleDownloadWidgetBundle: WidgetBundle {
    var body: some Widget {
        DownloadLiveActivityWidget<BibleDownloadAttributes>()
        DownloadLiveActivityWidget<EpisodeDownloadAttributes>()
    }
}
