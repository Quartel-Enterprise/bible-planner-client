import SwiftUI
import WatchShared

/// A chapter's text, or why it isn't on the watch yet. What comes after the reading goes at its end, where the person is
/// by then.
struct WatchChapterTextView<Actions: View>: View {
    /// The version the text is in, where it can be changed.
    struct Version {
        let id: String
        let onClick: () -> Void
    }

    let content: any WatchReaderContent
    let title: String
    /// The Bible version and where the chapter is in the reading.
    let details: String
    let version: Version?
    let onRetryClick: () -> Void
    @ViewBuilder let actions: Actions

    var body: some View {
        text
            .navigationTitle {
                Text(title)
                    .foregroundStyle(.tint)
            }
    }

    @ViewBuilder private var text: some View {
        switch content {
        case let content as WatchReaderContentVerses: chapter(content.verses)
        case is WatchReaderContentNoConnection:
            missingText(symbol: "wifi.slash", title: WatchText.text("no_connection_title"), note: "reader_no_connection_note")
        case is WatchReaderContentFailed:
            missingText(symbol: "exclamationmark.circle", title: title, note: "reader_failed_note")
        default: downloading
        }
    }

    private func chapter(_ verses: [WatchVerseModel]) -> some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 6) {
                detailsLabel
                ForEach(verses, id: \.number) { verse in
                    WatchVerseText(verse: verse)
                }
                VStack(spacing: 6) { actions }
                    .padding(.top, 10)
            }
            .padding(.horizontal, 4)
        }
    }

    private var downloading: some View {
        WatchTextPage {
            detailsLabel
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

    @ViewBuilder private var detailsLabel: some View {
        let label = Text(details)
            .font(.footnote)
            .foregroundStyle(.secondary)
        if let version {
            Button(action: version.onClick) {
                HStack(spacing: 4) {
                    label
                    Image(systemName: "chevron.right")
                        .font(.caption2)
                        .foregroundStyle(.tint)
                        .accessibilityHidden(true)
                }
                .frame(minHeight: 32)
                .contentShape(.rect)
            }
            .buttonStyle(.plain)
            .accessibilityHint(WatchText.text("versions_open_hint"))
        } else {
            label
        }
    }

    private func missingText(symbol: String, title: String, note: String) -> some View {
        WatchMessagePage(
            symbol: symbol,
            title: title,
            note: WatchText.text(note),
            buttonText: WatchText.text("try_again"),
            onButtonClick: onRetryClick
        ) {
            // A version picked offline may have no text here, while the one read before still does.
            if let version {
                WatchSmallButton(onClick: version.onClick) {
                    Text("\(version.id) \(Image(systemName: "chevron.right"))")
                }
                .padding(.top, 2)
                .accessibilityLabel(version.id)
                .accessibilityHint(WatchText.text("versions_open_hint"))
            }
        }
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
