import Shared
import SwiftUI

/// The edges of the selected phrase that stand in one verse, as offsets into its text.
struct ReadPhraseEdges: Equatable {
    var start: Int?
    var end: Int?

    init(_ selection: PhraseSelectionUiModel?, chapter: ReadChapterUiModel, verseNumber: Int32) {
        guard let selection, ReadChapterKey(selection.chapter) == ReadChapterKey(chapter) else { return }
        if selection.start.verseNumber == verseNumber {
            start = Int(selection.start.offset)
        }
        if selection.end.verseNumber == verseNumber {
            end = Int(selection.end.offset)
        }
    }

    var isEmpty: Bool {
        start == nil && end == nil
    }
}

/// The handle at an edge of the selected phrase: a bar along the line with a dot over the start or under the end, as
/// the system's text selection draws them.
enum PhraseHandleShape {
    static let dotRadius: CGFloat = 6
    static let barWidth: CGFloat = 2

    static func dotCenter(caret: CGRect, isEnd: Bool) -> CGPoint {
        CGPoint(x: caret.midX, y: isEnd ? caret.maxY + dotRadius : caret.minY - dotRadius)
    }

    static func path(caret: CGRect, isEnd: Bool) -> Path {
        let center = dotCenter(caret: caret, isEnd: isEnd)
        var path = Path(caret.insetBy(dx: -barWidth / 2, dy: 0))
        path.addEllipse(
            in: CGRect(x: center.x, y: center.y, width: 0, height: 0).insetBy(dx: -dotRadius, dy: -dotRadius)
        )
        return path
    }
}

/// The handles of the phrase over a verse's words. VoiceOver can't drag them, so they stay out of its way.
struct PhraseHandles: View {
    let edges: ReadPhraseEdges
    let layout: Text.Layout
    let text: String

    var body: some View {
        let words = VerseTextLayout(layout, text: text)
        ZStack {
            if let caret = edges.start.flatMap({ words.caret(at: $0, isEnd: false) }) {
                PhraseHandleShape.path(caret: caret, isEnd: false)
            }
            if let caret = edges.end.flatMap({ words.caret(at: $0, isEnd: true) }) {
                PhraseHandleShape.path(caret: caret, isEnd: true)
            }
        }
        .foregroundStyle(Color.accentColor)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// How the reader paints parts of a verse: a highlight in its own color, and the selected phrase in the accent, or
/// under a dotted line where a color already shows which words they are.
enum ReadPhraseStyle {
    /// The selected phrase's words, and those a Pencil's stroke is about to highlight.
    static let selectionTint = Color.accentColor.opacity(0.25)

    static func apply(to text: inout AttributedString, verse: VerseUiModel) {
        for range in verse.highlightRanges {
            guard let words = text.range(from: range.start, to: range.endExclusive) else { continue }
            text[words].backgroundColor = ReadHighlight.background(range.color)
        }
        guard let phrase = verse.selectedPhrase, let words = text.range(from: phrase.start, to: phrase.endExclusive)
        else { return }
        // The runs are read first: changing the text while its runs are read would copy it whole.
        let runs = text[words].runs.map { (range: $0.range, isPlain: $0.backgroundColor == nil) }
        for run in runs {
            if run.isPlain {
                text[run.range].backgroundColor = selectionTint
            } else {
                text[run.range].underlineStyle = Text.LineStyle(pattern: .dot)
            }
        }
    }
}

private extension AttributedString {
    /// Nothing when the offsets, in UTF-16 units, no longer fit the text, as another version's would not.
    func range(from start: Int32, to end: Int32) -> Range<AttributedString.Index>? {
        guard start >= 0, start < end else { return nil }
        return Range(NSRange(location: Int(start), length: Int(end - start)), in: self)
    }
}

/// Over the bottom of the text: that the stylus highlighted a phrase, with its undo, and the first time the hint of
/// how to select one.
struct ReadPhraseNotices: View {
    /// The stroke whose highlight the notice is about, or nothing with no notice.
    let highlightedStroke: Int32?
    let isHintShown: Bool
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void

    var body: some View {
        VStack(spacing: 0) {
            if highlightedStroke != nil {
                ReadPhraseNoticeCard(
                    text: strings.text("phrase_highlighted"),
                    actionTitle: strings.text("phrase_highlight_undo"),
                    action: { onEvent(ReadPhraseUiEventOnPhraseHighlightUndoClick.shared) }
                )
                .padding(.top, 10)
                .transition(.move(edge: .bottom).combined(with: .opacity))
            }
            if isHintShown {
                ReadPhraseNoticeCard(
                    text: hint,
                    actionTitle: strings.text("phrase_hint_dismiss"),
                    action: { onEvent(ReadPhraseUiEventOnPhraseHintDismissClick.shared) }
                )
                .padding(.top, 10)
                .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .animation(.snappy, value: highlightedStroke)
        .animation(.snappy, value: isHintShown)
        // Another stroke while the notice shows changes only the number, and is said again.
        .onChange(of: highlightedStroke) { _, stroke in
            if stroke != nil {
                AccessibilityNotification.Announcement(strings.text("phrase_highlighted")).post()
            }
        }
    }

    /// A finger holds a word, and a Mac's mouse drags over the text.
    private var hint: String {
        #if os(iOS)
        strings.text("phrase_hint")
        #else
        strings.text("phrase_hint_mouse")
        #endif
    }
}

/// A line of text and its one action on a floating card, one under the other at an accessibility text size.
private struct ReadPhraseNoticeCard: View {
    let text: String
    let actionTitle: String
    let action: () -> Void

    var body: some View {
        TextWithActionLayout {
            Text(text)
                .font(.subheadline)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
            Button(actionTitle, action: action)
                .font(.subheadline.weight(.semibold))
                .buttonStyle(.bordered)
                .buttonBorderShape(.capsule)
        }
        .padding(.leading, 18)
        .padding(.trailing, 12)
        .padding(.vertical, 10)
        .glassCard(cornerRadius: 26)
    }
}

/// The room around the verses' words, where a tap ends a phrase's selection.
struct OutsideTextTapArea: View {
    let onTap: (CGPoint) -> Void

    var body: some View {
        Color.clear
            .contentShape(Rectangle())
            .onOutsideTextTap(perform: onTap)
            .accessibilityHidden(true)
    }
}

extension View {
    /// A tap on something that stands around the verses' words, told with its place in `VerseTextPlacements.space`.
    /// Nil takes no tap.
    func onOutsideTextTap(perform action: ((CGPoint) -> Void)?) -> some View {
        gesture(
            SpatialTapGesture(coordinateSpace: VerseTextPlacements.space).onEnded { action?($0.location) },
            isEnabled: action != nil
        )
    }
}
