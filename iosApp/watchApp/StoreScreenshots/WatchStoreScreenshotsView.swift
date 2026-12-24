#if DEBUG
import SwiftUI
import WatchShared

/// The app's own screens over the sample reading: Today over the seeded database, the others over the states the Wear OS
/// screenshots draw too, since playing a chapter or an episode takes the server.
struct WatchStoreScreenshotsView: View {
    let run: WatchStoreScreenshotsRun

    var body: some View {
        screen.onAppear { WatchStoreScreenshotsRun.markReady() }
    }

    @ViewBuilder private var screen: some View {
        switch run.screen {
        case .today: WatchHomeView()
        case .reader:
            if let state = samples.createReader(languageTag: run.languageTag) as? WatchReaderUiStateLoaded {
                pushed { WatchReaderView(state: state, onEvent: { _ in }) }
            }
        case .listening:
            pushed { WatchListeningView(uiState: samples.createListening(languageTag: run.languageTag), onEvent: { _ in }) }
        case .dayComplete:
            if let state = samples.createDayComplete() as? WatchDayCompleteUiStateLoaded {
                WatchDayCompleteView(state: state)
            }
        case .episodes: episodes
        case .episodePlayer:
            pushed {
                WatchEpisodePlayerStateView(
                    uiState: samples.createEpisodePlayer(languageTag: run.languageTag),
                    onEvent: { _ in }
                )
            }
        }
    }

    private var samples: WatchStoreScreenshots {
        WatchStoreScreenshots.shared
    }

    /// The home's second page, as `WatchHomeView` lays it out.
    private var episodes: some View {
        NavigationStack {
            TabView(selection: .constant(1)) {
                Color.clear.tag(0)
                WatchEpisodesView(uiState: samples.createEpisodes(languageTag: run.languageTag), onEvent: { _ in }).tag(1)
            }
            .tabViewStyle(.verticalPage)
        }
    }

    /// Over the home, as these screens open in the app, with the system's back button.
    private func pushed(@ViewBuilder _ screen: @escaping () -> some View) -> some View {
        NavigationStack {
            Color.clear.navigationDestination(isPresented: .constant(true), destination: screen)
        }
    }
}
#endif
