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
            // Nothing is left to play, so the celebration doesn't lead back to the player.
            onClose()
            onDayComplete(action.day)
        case is WatchListeningUiActionClose: onClose()
        default: break
        }
    }
}

private struct WatchListeningView: View {
    let uiState: any WatchListeningUiState
    let onEvent: (any WatchListeningUiEvent) -> Void

    var body: some View {
        switch uiState {
        case let state as WatchListeningUiStatePlayer: WatchListeningPlayerView(state: state, onEvent: onEvent)
        case is WatchListeningUiStateNoOutput: noOutput
        case let state as WatchListeningUiStatePreparing: preparing(state)
        case let state as WatchListeningUiStateFinished: finished(state)
        case let state as WatchListeningUiStateLimitReached: limitReached(state)
        case let state as WatchListeningUiStateUnavailable: unavailable(state)
        default: ProgressView()
        }
    }

    private var noOutput: some View {
        message(
            symbol: "headphones",
            title: WatchText.text("listening_no_output_title"),
            note: "listening_no_output_note",
            button: "listening_choose_headphones",
            event: WatchListeningUiEventOnConnectHeadphonesClick.shared
        )
    }

    private func preparing(_ state: WatchListeningUiStatePreparing) -> some View {
        WatchCenteredPage {
            ProgressView()
                .padding(.bottom, 8)
            Text(WatchText.text("listening_preparing"))
                .font(.headline)
            Text(state.title)
                .font(.footnote)
                .foregroundStyle(.secondary)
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
            Image(systemName: "checkmark")
                .font(.title2.weight(.semibold))
                .foregroundStyle(.tint)
                .padding(.bottom, 4)
                .accessibilityHidden(true)
            Text(WatchText.text("listening_finished", state.title))
                .font(.title3.bold())
            Text(
                state.nextTitle.map { WatchText.text("listening_playing_next", $0) }
                    ?? WatchText.text("listening_whole_chapter_heard")
            )
            .font(.footnote)
            .foregroundStyle(.secondary)
            if state.canMarkAsRead {
                Button(WatchText.text("dismiss")) { onEvent(WatchListeningUiEventOnDismissClick.shared) }
                    .buttonStyle(.bordered)
                    .buttonBorderShape(.capsule)
                    .controlSize(.small)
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
        return message(
            symbol: symbol,
            title: title,
            note: note,
            button: "try_again",
            event: WatchListeningUiEventOnRetryClick.shared
        )
    }

    private func message(
        symbol: String,
        title: String,
        note: String,
        button: String,
        event: any WatchListeningUiEvent
    ) -> some View {
        WatchMessagePage(
            symbol: symbol,
            title: title,
            note: WatchText.text(note),
            buttonText: WatchText.text(button),
            onButtonClick: { onEvent(event) }
        )
    }
}
