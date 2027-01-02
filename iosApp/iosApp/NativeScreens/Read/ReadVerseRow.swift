import Shared
import SwiftUI

/// A verse: its section heading, if any, then its number and text. A tap selects it for the shared selection panel
/// (highlight, note, share, copy); a note over it shows at the trailing edge. While the narration reads it, it is
/// tinted and the word being read is marked.
///
/// The words answer to `readPhraseGestures`, on the whole text, which select a phrase of the verse too; the row's own tap
/// is its number's.
struct ReadVerseRow: View {
    private static let verticalPadding = VerseTextPlacements.verticalReach
    private static let noteMarkWidth: CGFloat = 40
    private static let listeningOpacity = 0.12

    let chapter: ChapterRef
    let verse: VerseUiModel
    let style: ReadTextStyle
    let isNoteMarkShown: Bool
    /// The margin shows the notes themselves: the mark leaves its room empty, so no line of the text moves.
    var isNoteInMargin = false
    let flashOpacity: Double
    let isListening: Bool
    /// The word being read, in the heading or the verse text; only on the verse being read.
    let spokenWord: ListeningWordSpanUiModel?
    /// The edges of the selected phrase that stand in this verse.
    let phraseEdges: ReadPhraseEdges
    /// Kept up to date with where the words are, for the touches on them.
    let placement: VerseTextPlacement
    let pencilStroke: PencilStroke
    let strings: ReadText
    let onTap: () -> Void
    let onNoteTap: (VerseNoteMarkUiModel) -> Void
    /// Nil while a tap on the heading does nothing here, which leaves its taps to the system's own selection.
    let onHeadingTap: ((CGPoint) -> Void)?
    /// Hears how much of the row the section heading takes over the verse.
    var onHeadingHeightChange: ((CGFloat) -> Void)?

    var body: some View {
        let noteMark = isNoteMarkShown ? verse.noteMark : nil
        VStack(alignment: .leading, spacing: 0) {
            if let heading = verse.heading {
                // Out of the verse's tap target, since it titles a section rather than one verse.
                Text(spokenText(heading, target: .heading, isTextUntrimmed: false))
                    .font(style.font(scale: 0.94).weight(.semibold).italic())
                    .lineSpacing(style.lineSpacing)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.top, 18)
                    .padding(.bottom, 2)
                    .textSelection(.enabled)
                    .onOutsideTextTap(perform: onHeadingTap)
                    .accessibilityAddTraits(.isHeader)
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { onHeadingHeightChange?($0) }
            }
            verseTarget(trailingInset: noteMark == nil ? 0 : Self.noteMarkWidth)
                .accessibilityLabel(strings.format("verse_label", Int(verse.number), verse.text))
                .accessibilityValue(accessibilityValue)
                .accessibilityHint(strings.text(verse.isSelected ? "deselect_verse_hint" : "select_verse_hint"))
                .accessibilityAddTraits(verse.isSelected ? .isSelected : [])
                .overlay(alignment: .topTrailing) {
                    if let noteMark, !isNoteInMargin {
                        ReadNoteMark(
                            position: noteMark.position,
                            isHandwritten: noteMark.isHandwritten,
                            iconTop: Self.verticalPadding + (style.lineHeight - ReadNoteMark.iconSize) / 2,
                            strings: strings,
                            onTap: { onNoteTap(noteMark) }
                        )
                        .frame(width: Self.noteMarkWidth)
                        .frame(maxHeight: .infinity)
                    }
                }
                .background(
                    RoundedRectangle(cornerRadius: 8)
                        .fill(Color.accentColor.opacity(max(flashOpacity, isListening ? Self.listeningOpacity : 0)))
                        .animation(.easeInOut(duration: 0.3), value: isListening)
                )
                .modifier(VerseHoverTint())
        }
        // Another Bible version may have no heading here, and a heading that is gone tells no height.
        .onChange(of: verse.heading == nil, initial: true) { _, isMissing in
            if isMissing { onHeadingHeightChange?(0) }
        }
    }

    /// The verse as one element that selects it whole, for VoiceOver too, which can't hold a word to pick a phrase.
    private func verseTarget(trailingInset: CGFloat) -> some View {
        verseLine
            .padding(.trailing, trailingInset)
            // Behind the words, whose own shape keeps their touches from it.
            .background {
                Color.clear
                    .contentShape(Rectangle())
                    .onTapGesture(perform: selectWholeVerse)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityAddTraits(.isButton)
            .accessibilityAction(.default, onTap)
            .selectedWithKeys(onSelect: onTap)
    }

    private func selectWholeVerse() {
        #if os(macOS)
        NSApp.endTextSelection()
        #else
        guard TextSelectionEnd.shared.takesTap else { return }
        #endif
        onTap()
    }

    private var accessibilityValue: String {
        var values: [String] = []
        if verse.highlightColor != nil {
            values.append(strings.text("highlighted"))
        }
        if !verse.highlightRanges.isEmpty {
            values.append(strings.text("phrase_highlighted"))
        }
        if verse.selectedPhrase != nil {
            values.append(VerseText(localization: strings.localization).text("phrase_selected"))
        }
        if isListening {
            values.append(ListeningText(localization: strings.localization, bookNames: [:]).text("being_read"))
        }
        return values.joined(separator: ", ")
    }

    /// The text with the word being read marked, when the narration reads `target`.
    private func spokenText(
        _ text: String,
        target: ListeningWordTargetKind,
        isTextUntrimmed: Bool
    ) -> AttributedString {
        var attributed = AttributedString(text)
        if let spokenWord, spokenWord.targetKind == target {
            ListeningWordStyle.apply(spokenWord.range(in: text, isTextUntrimmed: isTextUntrimmed), to: &attributed)
        }
        return attributed
    }

    private var verseLine: some View {
        // Aligned by baseline: the tall line height puts the text's first baseline well below its top.
        HStack(alignment: .firstTextBaseline, spacing: 9) {
            Text(verse.number, format: .number)
                .font(ReadTextStyle.displayFont(size: style.fontSize * 0.68, weight: .semibold, faces: style.faces))
                .foregroundStyle(.secondary)
                .frame(minWidth: style.fontSize * 1.2, alignment: .trailing)
                .allowsHitTesting(false)
            Text(verseText)
                .font(style.font())
                .lineSpacing(style.lineSpacing)
                .foregroundStyle(.primary)
                .onPreferenceChange(Text.LayoutKey.self) { [placement, text = verse.text] layouts in
                    placement.layout = layouts.first?.layout
                    placement.text = text
                }
                .overlayPreferenceValue(Text.LayoutKey.self, alignment: .topLeading) { layouts in
                    if Self.showsPhraseHandles, !phraseEdges.isEmpty, let layout = layouts.first?.layout {
                        PhraseHandles(edges: phraseEdges, layout: layout, text: verse.text)
                    }
                    #if os(iOS)
                    if let layout = layouts.first?.layout {
                        PencilStrokeMark(
                            stroke: pencilStroke,
                            chapter: chapter,
                            verseNumber: verse.number,
                            text: verse.text,
                            layout: layout
                        )
                    }
                    #endif
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .onGeometryChange(for: CGRect.self) { $0.frame(in: VerseTextPlacements.space) } action: { frame in
                    placement.frame = frame
                }
                // Inside the words' shape, so the gap between two verses is theirs and not the whole verse's tap.
                .padding(.vertical, Self.verticalPadding)
                .contentShape(Rectangle())
                .textPointer()
        }
    }

    /// A mouse drags over the words again, or clicks where the phrase should end, so on a Mac there is nothing to hold.
    private static var showsPhraseHandles: Bool {
        #if os(iOS)
        true
        #else
        false
        #endif
    }

    /// A highlight hugs the words on every line, like a marker, instead of filling the whole row.
    private var verseText: AttributedString {
        var text = AttributedString(verse.text)
        if let background = ReadHighlight.background(verse.highlightColor) {
            text.backgroundColor = background
        }
        ReadPhraseStyle.apply(to: &text, verse: verse)
        if verse.isSelected {
            text.underlineStyle = Text.LineStyle(pattern: .dot)
        }
        // The narration counts the verse's offsets from its trimmed text.
        if let spokenWord, spokenWord.targetKind == .verse {
            ListeningWordStyle.apply(spokenWord.range(in: verse.text, isTextUntrimmed: true), to: &text)
        }
        return text
    }
}

/// Counts the reader's scrolls: a verse that scrolls out from under a still pointer may not hear it leave.
@Observable
final class ReadHoverScrolls {
    var count = 0
}

/// A light tint behind the verse under a pointer or a hovering Apple Pencil: a finger never hovers. Its own state, so
/// the pointer crossing the verses redraws only the tint and not the verse's text.
private struct VerseHoverTint: ViewModifier {
    private static let opacity = 0.05

    @State private var isHovered = false
    @Environment(ReadHoverScrolls.self) private var scrolls: ReadHoverScrolls?

    func body(content: Content) -> some View {
        content
            .background(
                RoundedRectangle(cornerRadius: 8)
                    .fill(Color.primary.opacity(isHovered ? Self.opacity : 0))
                    .animation(.easeInOut(duration: 0.3), value: isHovered)
            )
            .onHover { isHovered = $0 }
            // A lazy row that scrolls away may never hear the pointer leave, and keeps its state.
            .onDisappear { isHovered = false }
            .onChange(of: scrolls?.count) { isHovered = false }
    }
}

private extension View {
    /// With the Mac's keyboard navigation on, a verse takes the focus as a button does, and Space or Return selects it.
    @ViewBuilder
    func selectedWithKeys(onSelect: @escaping () -> Void) -> some View {
        #if os(macOS)
        focusable(interactions: .activate)
            .onKeyPress(keys: [.space, .return], phases: .down) { _ in
                onSelect()
                return .handled
            }
        #else
        self
        #endif
    }

    /// The I-beam over words a Mac's mouse can drag over.
    @ViewBuilder
    func textPointer() -> some View {
        #if os(macOS)
        pointerStyle(.horizontalText)
        #else
        self
        #endif
    }
}

/// The note icon on the verse a note starts at, and the bar that joins the verses one note covers.
struct ReadNoteMark: View {
    static let iconSize: CGFloat = 18
    private static let barWidth: CGFloat = 2
    private static let lastBarEndInset: CGFloat = 6

    let position: VerseNoteMarkPosition
    let isHandwritten: Bool
    let iconTop: CGFloat
    let strings: ReadText
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            ZStack(alignment: .top) {
                if position.isLinkedAbove || position.isLinkedBelow {
                    Rectangle()
                        .fill(Color.accentColor.opacity(0.45))
                        .frame(width: Self.barWidth)
                        .padding(.top, position.hasIcon ? iconTop + Self.iconSize / 2 : 0)
                        .padding(.bottom, position.isLinkedBelow ? 0 : Self.lastBarEndInset)
                }
                if position.hasIcon {
                    Image(systemName: isHandwritten ? "pencil.line" : "note.text")
                        .font(.system(size: Self.iconSize * 0.8))
                        .foregroundStyle(Color.accentColor.opacity(0.85))
                        .frame(width: Self.iconSize + 6, height: Self.iconSize + 6)
                        .background(Color(uiColor: .systemBackground), in: Circle())
                        .padding(.top, iconTop - 3)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        // Only the verse a note starts at announces it; the bar below repeats the same action.
        .accessibilityHidden(!position.hasIcon)
        .accessibilityLabel(strings.text("open_note"))
        .accessibilityValue(isHandwritten ? VerseNoteText(localization: strings.localization).text("handwritten") : "")
    }
}
