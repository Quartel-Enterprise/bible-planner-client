import SwiftUI
import WatchShared

/// The home's second page: the episode to go on with.
struct WatchEpisodesScreen: View {
    let onOpenList: () -> Void
    let onOpenPlayer: (WatchEpisodeRoute) -> Void

    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createEpisodes() },
            onAction: handle
        ) { uiState, presenter in
            WatchEpisodesView(uiState: uiState, onEvent: presenter.onEvent)
        }
    }

    private func handle(_ action: any WatchEpisodesUiAction) {
        switch action {
        case is WatchEpisodesUiActionOpenEpisodeList: onOpenList()
        case let action as WatchEpisodesUiActionOpenPlayer:
            onOpenPlayer(WatchEpisodeRoute(bookId: action.bookId, episodeNumber: Int(action.episodeNumber)))
        default: break
        }
    }
}

private struct WatchEpisodesView: View {
    let uiState: any WatchEpisodesUiState
    let onEvent: (any WatchEpisodesUiEvent) -> Void

    var body: some View {
        switch uiState {
        case let state as WatchEpisodesUiStateLoaded: episode(state)
        case is WatchEpisodesUiStateNothingPublished:
            WatchTextPage {
                WatchKicker(text: WatchText.text("episodes_kicker"))
                Text(WatchText.text("episodes_nothing_published"))
                    .foregroundStyle(.secondary)
            }
        case let state as WatchEpisodesUiStateUnavailable:
            WatchEpisodesUnavailablePage(reason: state.reason) { onEvent(WatchEpisodesUiEventOnRetryClick.shared) }
        default: ProgressView()
        }
    }

    private func episode(_ state: WatchEpisodesUiStateLoaded) -> some View {
        WatchButtonPage(
            buttonText: WatchText.text("listen"),
            emphasis: .primary,
            onButtonClick: { onEvent(WatchEpisodesUiEventOnListenClick.shared) }
        ) {
            WatchKicker(text: kicker(of: state))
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
            Button {
                onEvent(WatchEpisodesUiEventOnAllEpisodesClick.shared)
            } label: {
                HStack(spacing: 4) {
                    Text(WatchText.text("all_episodes"))
                    Image(systemName: "chevron.forward")
                        .imageScale(.small)
                        .accessibilityHidden(true)
                }
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.capsule)
            .controlSize(.small)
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
