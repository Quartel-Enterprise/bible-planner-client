import SwiftUI

private struct WatchEpisodesView: View {
    var body: some View {
        WatchTextPage {
            WatchKicker(text: WatchText.text("episodes_kicker"))
            Text(WatchText.text("episodes_on_iphone"))
                .foregroundStyle(.secondary)
        }
    }
}
