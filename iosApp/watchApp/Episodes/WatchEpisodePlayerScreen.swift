import SwiftUI
import WatchShared

/// An episode, and the next ones it goes on to. Leaving the screen doesn't stop what is playing.
struct WatchEpisodePlayerScreen: View {
    let route: WatchEpisodeRoute
    /// False while the passage covers it: closing then waits for its return, or the passage would stay alone.
    let isVisible: Bool
    let onOpenChapter: (WatchChapterRoute) -> Void
    let onClose: () -> Void

    var body: some View {
        WatchPresenterView(
            isVisible: isVisible,
            createHolder: {
                try WatchScreens.shared.createEpisodePlayer(
                    bookId: route.bookId,
                    episodeNumber: Int32(route.episodeNumber),
                    shouldResume: route.shouldResume
                )
            },
            onAction: handle
        ) { uiState, presenter in
            WatchEpisodePlayerStateView(uiState: uiState, onEvent: presenter.onEvent)
        }
    }

    private func handle(_ action: any WatchEpisodePlayerUiAction) {
        switch action {
        case let action as WatchEpisodePlayerUiActionOpenChapter:
            onOpenChapter(WatchChapterRoute(bookId: action.bookId, chapterNumber: Int(action.chapterNumber)))
        case is WatchEpisodePlayerUiActionClose: onClose()
        default: break
        }
    }
}

/// Not private: a store screenshot draws it over the sample reading (WatchStoreScreenshotsView).
struct WatchEpisodePlayerStateView: View {
    let uiState: any WatchEpisodePlayerUiState
    let onEvent: (any WatchEpisodePlayerUiEvent) -> Void

    var body: some View {
        switch uiState {
        case let state as WatchEpisodePlayerUiStatePlayer: WatchEpisodePlayerView(state: state, onEvent: onEvent)
        case is WatchEpisodePlayerUiStateNoOutput:
            WatchNoOutputPage { onEvent(WatchEpisodePlayerUiEventOnConnectHeadphonesClick.shared) }
        case let state as WatchEpisodePlayerUiStatePreparing:
            WatchPreparingPage(title: WatchText.text("episode_preparing"), name: state.title)
        case let state as WatchEpisodePlayerUiStateFinished: finished(state)
        case is WatchEpisodePlayerUiStateLocked: locked
        case let state as WatchEpisodePlayerUiStateUnavailable:
            WatchEpisodesUnavailablePage(
                reason: state.reason,
                noConnectionNote: "episode_no_connection_note",
                unavailableTitle: "episode_unavailable_title"
            ) { onEvent(WatchEpisodePlayerUiEventOnRetryClick.shared) }
        default: ProgressView()
        }
    }

    @ViewBuilder private func finished(_ state: WatchEpisodePlayerUiStateFinished) -> some View {
        if let next = state.nextEpisode {
            WatchButtonPage(
                buttonText: WatchText.text("episode_listen_now"),
                emphasis: .primary,
                onButtonClick: { onEvent(WatchEpisodePlayerUiEventOnNextClick.shared) }
            ) {
                WatchFinishedMessage(
                    title: WatchText.text("episode_finished"),
                    note: WatchText.text("episode_next", next.title)
                )
                countdown(to: next, seconds: state.countdownSeconds?.intValue)
            }
        } else {
            WatchButtonPage(
                buttonText: WatchText.text("dismiss"),
                emphasis: .secondary,
                onButtonClick: { onEvent(WatchEpisodePlayerUiEventOnDismissClick.shared) }
            ) {
                WatchFinishedMessage(title: WatchText.text("episode_finished"), note: WatchText.text("episode_last"))
            }
        }
    }

    @ViewBuilder private func countdown(to next: WatchNextEpisodeModel, seconds: Int?) -> some View {
        Text(
            seconds.map { WatchText.text("episode_countdown", Int(next.number), $0) }
                ?? WatchText.text("episode_number", Int(next.number))
        )
        .font(.footnote)
        .monospacedDigit()
        .foregroundStyle(.secondary)
        WatchSmallButton(text: WatchText.text(seconds == nil ? "dismiss" : "episode_cancel")) {
            if seconds == nil {
                onEvent(WatchEpisodePlayerUiEventOnDismissClick.shared)
            } else {
                onEvent(WatchEpisodePlayerUiEventOnCountdownCancelClick.shared)
            }
        }
        .fixedSize()
        .padding(.top, 8)
    }

    /// The subscription is only sold on the iPhone, which the watch can't bring to the front, so there is no button.
    private var locked: some View {
        WatchTextPage {
            WatchMessage(
                symbol: "lock",
                title: WatchText.text("episode_locked"),
                note: WatchText.text("episode_locked_note")
            )
        }
    }
}
