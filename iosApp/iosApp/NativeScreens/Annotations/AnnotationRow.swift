import Observation
import Shared
import SwiftUI

/// An annotated passage: what was marked, its reference and version, its text and note, and its actions in a menu,
/// a long press or a swipe.
struct AnnotationRow: View {
    private let textLineLimit = 2
    private let noteLineLimit = 3

    let item: AnnotationItemUiModel
    /// On a wide screen the verse text shows whole, as the shared wide layout does.
    let isWide: Bool
    let strings: AnnotationsText
    let onEvent: (AnnotationsUiEvent) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Button {
                onEvent(AnnotationsUiEventOnItemClick(item: item))
            } label: {
                details
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            Menu {
                menuItems
            } label: {
                // The color by name: inside a button, the hierarchical styles are shades of the tint.
                Image(systemName: "ellipsis")
                    .foregroundStyle(Color.secondary)
                    .frame(width: 32, height: 32)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(strings.text("more_options"))
        }
        .contextMenu { menuItems }
        .swipeActions(edge: .trailing) {
            // Not a destructive role: the removal waits for the confirmation, so the row must stay in the list.
            Button {
                onEvent(AnnotationsUiEventOnRemoveClick(item: item))
            } label: {
                Label(strings.text("remove"), systemImage: "trash")
            }
            .tint(.red)
        }
    }

    private var details: some View {
        let passage = item.passage
        return HStack(alignment: .top, spacing: 12) {
            AnnotationTile(passage: passage, highlightColor: passage.highlightColor ?? item.phrases.first?.color)
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    Text(strings.reference(passage))
                        .font(.subheadline.bold())
                    Text(verbatim: "· \(item.versionAbbreviation)")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
                if !item.phrases.isEmpty {
                    ForEach(Array(item.phrases.enumerated()), id: \.offset) { _, phrase in
                        Text(markedPhrase(phrase))
                            .font(.system(.subheadline, design: .serif))
                            .lineLimit(isWide ? nil : textLineLimit)
                    }
                } else if !item.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    Text(item.text)
                        .font(.system(.subheadline, design: .serif))
                        .lineLimit(isWide ? nil : textLineLimit)
                }
                if let note = passage.note {
                    // A note written only by hand has no text to quote.
                    if !note.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        Text(verbatim: "“\(note.text)”")
                            .font(.footnote.italic())
                            .foregroundStyle(.secondary)
                            .lineLimit(noteLineLimit)
                    }
                    if note.hasDrawing {
                        AnnotationNoteDrawing(noteId: note.id, strings: VerseNoteText(localization: strings.localization))
                            .id(note.id)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    /// A highlighted phrase of the passage, marked with its color as in the reader.
    private func markedPhrase(_ phrase: AnnotationPhraseUiModel) -> AttributedString {
        var quote = AttributedString(phrase.quote)
        quote.backgroundColor = ReadHighlight.background(phrase.color)
        return quote
    }

    @ViewBuilder
    private var menuItems: some View {
        let hasNote = item.passage.note != nil
        Button {
            onEvent(AnnotationsUiEventOnOpenInChapterClick(item: item))
        } label: {
            Label(strings.text("open_in_chapter"), systemImage: "book")
        }
        Button {
            onEvent(AnnotationsUiEventOnNoteClick(item: item))
        } label: {
            Label(strings.text(hasNote ? "edit_note" : "add_note"), systemImage: hasNote ? "pencil" : "square.and.pencil")
        }
        Button {
            onEvent(AnnotationsUiEventOnShareClick(item: item))
        } label: {
            Label(strings.text("share"), systemImage: "square.and.arrow.up")
        }
        Button(role: .destructive) {
            onEvent(AnnotationsUiEventOnRemoveClick(item: item))
        } label: {
            Label(strings.text("remove"), systemImage: "trash")
        }
    }
}

/// A note's handwriting, small. It reads the drawing only while the row is on screen: that is also what downloads one
/// that hasn't arrived.
private struct AnnotationNoteDrawing: View {
    /// The same for every drawing, and while one loads, so the rows below don't move when it arrives.
    private static let size = CGSize(width: 220, height: 72)

    let noteId: String
    let strings: VerseNoteText

    @State private var source: AnnotationNoteDrawingSource?

    var body: some View {
        Group {
            if let drawing = source?.content?.drawing {
                NoteDrawingView(drawing: drawing, strings: strings, fit: .content)
                    .frame(width: Self.size.width, height: Self.size.height, alignment: .topLeading)
            } else if source?.isLoading ?? true {
                Color.clear
                    .frame(width: Self.size.width, height: Self.size.height)
            } else {
                NoteDrawingPreview(
                    drawing: nil,
                    status: source?.content?.drawingStatus ?? .notDownloaded,
                    strings: strings
                )
            }
        }
        .padding(.top, 4)
        .onAppear {
            if source == nil {
                source = AnnotationNoteDrawingSource(noteId: noteId)
            }
        }
        .onDisappear {
            source?.clear()
            source = nil
        }
    }
}

/// Follows one note's drawing in the shared code until it is cleared.
@Observable
private final class AnnotationNoteDrawingSource {
    private(set) var content: NoteDrawingContent?

    @ObservationIgnored private let drawing: NativeNoteDrawing?
    @ObservationIgnored private var watch: (any Watch)?

    var isLoading: Bool {
        content == nil && drawing != nil
    }

    init(noteId: String) {
        // Koin only fails here on a wiring bug; the row then says there is a drawing without showing it.
        drawing = try? NativeNoteDrawing(noteId: noteId)
        watch = drawing?.contentWatcher.observe { [weak self] content in
            self?.content = content
        }
    }

    deinit {
        // SwiftUI can drop a row without telling it that it disappeared.
        clear()
    }

    func clear() {
        watch?.cancel()
        watch = nil
        drawing?.clear()
    }
}

/// What was marked on a passage: its highlight color behind the icons of a highlight, a save and a note.
private struct AnnotationTile: View {
    private let tileSize: CGFloat = 44
    /// The shared tile's ink over a highlight color, legible on every palette color in both themes.
    private let inkOnHighlight = Color(.sRGB, red: 26.0 / 255, green: 27.0 / 255, blue: 33.0 / 255, opacity: 0.72)

    let passage: AnnotatedPassage
    /// The passage's, or its first phrase's when only phrases are highlighted.
    let highlightColor: (any HighlightColor)?

    var body: some View {
        let background = ReadHighlight.background(highlightColor)
        let icons = iconNames
        HStack(spacing: 1) {
            ForEach(icons, id: \.self) { icon in
                Image(systemName: icon)
                    .font(.system(size: iconSize(count: icons.count)))
                    .foregroundStyle(tint(isOnHighlight: background != nil))
            }
        }
        .frame(width: tileSize, height: tileSize)
        .background(background ?? Color(uiColor: .secondarySystemFill), in: RoundedRectangle(cornerRadius: 12))
        .accessibilityHidden(true)
    }

    private var iconNames: [String] {
        var names: [String] = []
        if highlightColor != nil { names.append("highlighter") }
        if passage.isSaved { names.append("bookmark.fill") }
        if let note = passage.note { names.append(note.hasDrawing ? "pencil.line" : "note.text") }
        return names
    }

    /// Small enough for them all to fit across the tile.
    private func iconSize(count: Int) -> CGFloat {
        switch count {
        case 1: 18
        case 2: 13
        default: 10
        }
    }

    private func tint(isOnHighlight: Bool) -> Color {
        // Neutral off a highlight: the highlight colors are the only strong ones on this screen.
        isOnHighlight ? inkOnHighlight : .secondary
    }
}
