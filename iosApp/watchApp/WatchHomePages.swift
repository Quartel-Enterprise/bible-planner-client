import SwiftUI

enum WatchHomePage {
    case today
    case episodes
}

/// How the home lays its two pages out. Apart from `WatchHomeView`, so a store screenshot of the second page, over sample
/// data, is laid out by the same code.
struct WatchHomePages<Today: View, Episodes: View>: View {
    @Binding var page: WatchHomePage
    @ViewBuilder let today: Today
    @ViewBuilder let episodes: Episodes

    var body: some View {
        TabView(selection: $page) {
            today.tag(WatchHomePage.today)
            episodes.tag(WatchHomePage.episodes)
        }
        .tabViewStyle(.verticalPage)
    }
}
