import WidgetKit
import SwiftUI

@main
struct BibleDownloadWidgetBundle: WidgetBundle {
    var body: some Widget {
        TodayWidget()
        DownloadLiveActivityWidget<BibleDownloadAttributes>()
        DownloadLiveActivityWidget<EpisodeDownloadAttributes>()
    }
}
