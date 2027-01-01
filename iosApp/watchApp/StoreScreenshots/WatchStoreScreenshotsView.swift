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
            pushed { WatchReaderView(state: samples.createReader(languageTag: run.languageTag), onEvent: { _ in }) }
        case .listening:
            pushed { WatchListeningView(uiState: samples.createListening(languageTag: run.languageTag), onEvent: { _ in }) }
        case .dayComplete: WatchDayCompleteView(state: samples.createDayComplete())
        case .episodes: episodes
        case .episodePlayer:
            pushed {
                WatchEpisodePlayerStateView(
                    uiState: samples.createEpisodePlayer(
                        languageTag: run.languageTag,
                        coverUrl: run.picturesDirectory.map {
                            URL(fileURLWithPath: $0).appendingPathComponent("episode_0.webp").absoluteString
                        }
                    ),
                    onEvent: { _ in }
                )
            }
        }
    }

    private var samples: WatchStoreScreenshots {
        WatchStoreScreenshots.shared
    }

    /// The home's second page.
    private var episodes: some View {
        NavigationStack {
            WatchHomePages(page: .constant(.episodes)) {
                Color.clear
            } episodes: {
                WatchEpisodesView(
                    uiState: samples.createEpisodes(languageTag: run.languageTag),
                    nowPlaying: nil,
                    onOpenNowPlaying: {},
                    onEvent: { _ in }
                )
            }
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
