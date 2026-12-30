import SwiftUI
import WatchShared

/// A chapter of the day. The next one takes its place, so going back leads to where the reading was opened from.
struct WatchReaderScreen: View {
    let route: WatchReadingRoute
    let onOpenNext: (WatchReadingRoute) -> Void
    let onOpenListening: (WatchReadingRoute) -> Void
    let onOpenVersions: () -> Void
    let onDayComplete: (PlanDayLocationModel) -> Void
    let onClose: () -> Void

    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createReader(day: route.day, rowIndex: route.kotlinRowIndex) },
            onAction: handle
        ) { uiState, presenter in
            if let state = uiState as? WatchReaderUiStateLoaded {
                WatchReaderView(state: state, onEvent: presenter.onEvent)
            } else {
                ProgressView()
            }
        }
    }

    private func handle(_ action: any WatchReaderUiAction) {
        switch action {
        case let action as WatchReaderUiActionOpenReader:
            onOpenNext(WatchReadingRoute(day: action.day, rowIndex: Int(action.rowIndex)))
        case let action as WatchReaderUiActionOpenListening:
            onOpenListening(WatchReadingRoute(day: action.day, rowIndex: Int(action.rowIndex)))
        case let action as WatchReaderUiActionShowDayComplete: onDayComplete(action.day)
        case is WatchReaderUiActionOpenVersions: onOpenVersions()
        case is WatchReaderUiActionClose: onClose()
        default: break
        }
    }
}

/// Not private: a store screenshot draws it over the sample reading (WatchStoreScreenshotsView).
struct WatchReaderView: View {
    let state: WatchReaderUiStateLoaded
    let onEvent: (any WatchReaderUiEvent) -> Void

    var body: some View {
        WatchChapterTextView(
            content: state.content,
            title: WatchScreens.shared.getReadingLabel(passages: [state.passage]),
            details: WatchText.text(
                "reader_position",
                state.versionId,
                Int(state.position),
                Int(state.totalPassages)
            ),
            version: .init(id: state.versionId) { onEvent(WatchReaderUiEventOnVersionClick.shared) },
            onRetryClick: { onEvent(WatchReaderUiEventOnRetryClick.shared) }
        ) {
            WatchPageButton(text: WatchText.text("listen_to_chapter"), emphasis: .secondary) {
                onEvent(WatchReaderUiEventOnListenClick.shared)
            }
            if let nextPassage = state.nextPassage {
                // The chapter's number comes last, and one line would cut it off after a long book name.
                WatchPageButton(text: nextLabel(nextPassage), emphasis: .secondary, lineLimit: 2) {
                    onEvent(WatchReaderUiEventOnNextClick.shared)
                }
            }
            WatchPageButton(
                text: WatchText.text(state.passage.isRead ? "mark_as_unread" : "mark_as_read"),
                emphasis: state.passage.isRead ? .secondary : .primary
            ) {
                onEvent(WatchReaderUiEventOnReadToggle.shared)
            }
        }
    }

    private func nextLabel(_ passage: PassageModel) -> String {
        WatchText.text("next_chapter", WatchScreens.shared.getReadingLabel(passages: [passage]))
    }
}
