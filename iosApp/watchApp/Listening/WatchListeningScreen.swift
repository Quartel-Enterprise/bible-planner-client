import SwiftUI
import WatchShared

/// The narration of the day's reading, or of one chapter of it. Leaving the screen doesn't stop what is playing.
struct WatchListeningScreen: View {
    let route: WatchReadingRoute
    let onDayComplete: (PlanDayLocationModel) -> Void
    let onClose: () -> Void

    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createListening(day: route.day, rowIndex: route.kotlinRowIndex) },
            onAction: handle
        ) { uiState, presenter in
            WatchListeningView(uiState: uiState, onEvent: presenter.onEvent)
        }
    }

    private func handle(_ action: any WatchListeningUiAction) {
        switch action {
        case let action as WatchListeningUiActionShowDayComplete:
            // With nothing left to play, the celebration doesn't lead back to the player.
            if !action.hasMoreToPlay { onClose() }
            onDayComplete(action.day)
        case is WatchListeningUiActionClose: onClose()
        default: break
        }
    }
}

/// Not private: a store screenshot draws it over the sample reading (WatchStoreScreenshotsView).
struct WatchListeningView: View {
    let uiState: any WatchListeningUiState
    let onEvent: (any WatchListeningUiEvent) -> Void

    var body: some View {
        switch uiState {
        case let state as WatchListeningUiStatePlayer: WatchListeningPlayerView(state: state, onEvent: onEvent)
        case is WatchListeningUiStateNoOutput:
            WatchNoOutputPage { onEvent(WatchListeningUiEventOnConnectHeadphonesClick.shared) }
        case let state as WatchListeningUiStatePreparing:
            WatchPreparingPage(title: WatchText.text("listening_preparing"), name: state.title)
        case let state as WatchListeningUiStateFinished: finished(state)
        case let state as WatchListeningUiStateLimitReached: limitReached(state)
        case let state as WatchListeningUiStateUnavailable: unavailable(state)
        default: ProgressView()
        }
    }

    /// A chapter already read has nothing left to ask, so leaving becomes the main button.
    private func finished(_ state: WatchListeningUiStateFinished) -> some View {
        WatchButtonPage(
            buttonText: WatchText.text(state.canMarkAsRead ? "mark_as_read" : "dismiss"),
            emphasis: state.canMarkAsRead ? .primary : .secondary,
            onButtonClick: {
                if state.canMarkAsRead {
                    onEvent(WatchListeningUiEventOnMarkAsReadClick.shared)
                } else {
                    onEvent(WatchListeningUiEventOnDismissClick.shared)
                }
            }
        ) {
            WatchFinishedMessage(
                title: WatchText.text("listening_finished", state.title),
                note: state.nextTitle.map { WatchText.text("listening_playing_next", $0) }
                    ?? WatchText.text("listening_whole_chapter_heard")
            )
            if state.canMarkAsRead {
                WatchSmallButton(text: WatchText.text("dismiss")) { onEvent(WatchListeningUiEventOnDismissClick.shared) }
                    .fixedSize()
                    .padding(.top, 8)
            }
        }
    }

    /// The subscription is only sold on the iPhone, which the watch can't bring to the front, so there is no button.
    private func limitReached(_ state: WatchListeningUiStateLimitReached) -> some View {
        WatchTextPage {
            WatchMessage(
                symbol: "lock",
                title: WatchText.text(state.isFreeChapterUsed ? "listening_limit_title" : "listening_pro_title"),
                note: WatchText.text("listening_limit_note")
            )
        }
    }

    private func unavailable(_ state: WatchListeningUiStateUnavailable) -> some View {
        let (symbol, title, note) = switch state.reason {
        case .noConnection:
            ("wifi.slash", WatchText.text("no_connection_title"), "listening_no_connection_note")
        case .versionNotNarrated:
            ("speaker.slash", WatchText.text("listening_version_title", state.versionId), "listening_version_note")
        case .narrationPaused:
            ("speaker.slash", WatchText.text("listening_paused_title"), "listening_paused_note")
        default:
            ("exclamationmark.circle", WatchText.text("listening_unavailable_title"), "listening_unavailable_note")
        }
        return WatchMessagePage(
            symbol: symbol,
            title: title,
            note: WatchText.text(note),
            buttonText: WatchText.text("try_again"),
            onButtonClick: { onEvent(WatchListeningUiEventOnRetryClick.shared) }
        )
    }
}
