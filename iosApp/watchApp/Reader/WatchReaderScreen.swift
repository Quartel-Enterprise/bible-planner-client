import SwiftUI
import WatchShared

/// A chapter of the day. The next one takes its place, so going back leads to where the reading was opened from.
struct WatchReaderScreen: View {
    let route: WatchReadingRoute
    let onOpenNext: (WatchReadingRoute) -> Void
    let onOpenListening: (WatchReadingRoute) -> Void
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
        case is WatchReaderUiActionClose: onClose()
        default: break
        }
    }
}

private struct WatchReaderView: View {
    let state: WatchReaderUiStateLoaded
    let onEvent: (any WatchReaderUiEvent) -> Void

    var body: some View {
        content
            .navigationTitle {
                Text(title)
                    .foregroundStyle(.tint)
            }
    }

    @ViewBuilder private var content: some View {
        switch state.content {
        case let content as WatchReaderContentVerses: chapter(content.verses)
        case is WatchReaderContentNoConnection:
            missingText(symbol: "wifi.slash", title: WatchText.text("no_connection_title"), note: "reader_no_connection_note")
        case is WatchReaderContentFailed:
            missingText(symbol: "exclamationmark.circle", title: title, note: "reader_failed_note")
        default: downloading
        }
    }

    private var title: String {
        WatchScreens.shared.getReadingLabel(passages: [state.passage])
    }

    /// The buttons come at the end of the text, where the person is once it is read.
    private func chapter(_ verses: [WatchVerseModel]) -> some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 6) {
                position
                ForEach(verses, id: \.number) { verse in
                    WatchVerseText(verse: verse)
                }
                VStack(spacing: 6) {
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
                .padding(.top, 10)
            }
            .padding(.horizontal, 4)
        }
    }

    private var downloading: some View {
        WatchTextPage {
            position
            VStack(alignment: .leading, spacing: 9) {
                ForEach([1, 0.92, 0.98, 0.7], id: \.self) { width in
                    Capsule()
                        .fill(.quaternary)
                        .frame(height: 13)
                        .scaleEffect(x: width, anchor: .leading)
                }
            }
            .padding(.vertical, 9)
            .accessibilityHidden(true)
            Text(WatchText.text("downloading_chapter", title))
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private var position: some View {
        Text(WatchText.text("reader_position", state.versionId, Int(state.position), Int(state.totalPassages)))
            .font(.footnote)
            .foregroundStyle(.secondary)
    }

    private func missingText(symbol: String, title: String, note: String) -> some View {
        WatchMessagePage(
            symbol: symbol,
            title: title,
            note: WatchText.text(note),
            buttonText: WatchText.text("try_again"),
            onButtonClick: { onEvent(WatchReaderUiEventOnRetryClick.shared) }
        )
    }

    private func nextLabel(_ passage: PassageModel) -> String {
        WatchText.text("next_chapter", WatchScreens.shared.getReadingLabel(passages: [passage]))
    }
}

private struct WatchVerseText: View {
    let verse: WatchVerseModel

    var body: some View {
        Text("\(number) \(Text(verse.text).font(.custom("Lora", size: 16, relativeTo: .body)))")
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var number: Text {
        Text(String(verse.number))
            .font(.caption2.weight(.semibold))
            .foregroundStyle(.secondary)
            .baselineOffset(4)
    }
}
