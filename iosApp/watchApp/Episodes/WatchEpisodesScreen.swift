import SwiftUI
import WatchShared

/// The home's second page: the episode to go on with.
struct WatchEpisodesScreen: View {
    let nowPlaying: (any WatchNowPlayingModel)?
    let onOpenNowPlaying: () -> Void
    let onOpenList: () -> Void
    let onOpenPlayer: (WatchEpisodeRoute) -> Void

    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createEpisodes() },
            onAction: handle
        ) { uiState, presenter in
            WatchEpisodesView(
                uiState: uiState,
                nowPlaying: nowPlaying,
                onOpenNowPlaying: onOpenNowPlaying,
                onEvent: presenter.onEvent
            )
        }
    }

    private func handle(_ action: any WatchEpisodesUiAction) {
        switch action {
        case is WatchEpisodesUiActionOpenEpisodeList: onOpenList()
        case let action as WatchEpisodesUiActionOpenPlayer:
            onOpenPlayer(
                WatchEpisodeRoute(
                    bookId: action.bookId,
                    episodeNumber: Int(action.episodeNumber),
                    shouldResume: true
                )
            )
        default: break
        }
    }
}

/// Not private: a store screenshot draws it over the sample reading (WatchStoreScreenshotsView).
struct WatchEpisodesView: View {
    let uiState: any WatchEpisodesUiState
    let nowPlaying: (any WatchNowPlayingModel)?
    let onOpenNowPlaying: () -> Void
    let onEvent: (any WatchEpisodesUiEvent) -> Void

    var body: some View {
        switch uiState {
        case let state as WatchEpisodesUiStateLoaded: episode(state)
        case is WatchEpisodesUiStateNothingPublished:
            WatchTextPage {
                WatchNowPlayingLine(nowPlaying: nowPlaying, onClick: onOpenNowPlaying) {
                    WatchKicker(text: WatchText.text("episodes_kicker"))
                }
                Text(WatchText.text("episodes_nothing_published"))
                    .foregroundStyle(.secondary)
            }
        case let state as WatchEpisodesUiStateUnavailable:
            WatchEpisodesUnavailablePage(
                reason: state.reason,
                onRetryClick: { onEvent(WatchEpisodesUiEventOnRetryClick.shared) },
                nowPlaying: nowPlaying,
                onOpenNowPlaying: onOpenNowPlaying
            )
        default: ProgressView()
        }
    }

    private func episode(_ state: WatchEpisodesUiStateLoaded) -> some View {
        WatchButtonPage(
            buttonText: WatchText.text("listen"),
            emphasis: .primary,
            onButtonClick: { onEvent(WatchEpisodesUiEventOnListenClick.shared) }
        ) {
            WatchNowPlayingLine(nowPlaying: nowPlaying, onClick: onOpenNowPlaying) {
                WatchKicker(text: kicker(of: state))
            }
            Text(state.title)
                .font(.title3.bold())
            Text(
                WatchText.text(
                    "episode_summary",
                    WatchScreens.shared.getBookName(bookId: state.bookId),
                    Int(state.episodeNumber),
                    Int(state.minutes)
                )
            )
            .font(.footnote)
            .foregroundStyle(.secondary)
            WatchSmallButton(onClick: { onEvent(WatchEpisodesUiEventOnAllEpisodesClick.shared) }) {
                HStack(spacing: 4) {
                    Text(WatchText.text("all_episodes"))
                    Image(systemName: "chevron.forward")
                        .imageScale(.small)
                        .accessibilityHidden(true)
                }
            }
            .fixedSize()
            .padding(.top, 8)
        }
    }

    private func kicker(of state: WatchEpisodesUiStateLoaded) -> String {
        switch state.kind {
        case .start: WatchText.text("episodes_start_kicker")
        case .listenAgain: WatchText.text("episodes_again_kicker")
        default: WatchText.text("episodes_continue_kicker")
        }
    }
}
