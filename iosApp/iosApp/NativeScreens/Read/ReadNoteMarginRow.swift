#if os(macOS)
import Shared
import SwiftUI

/// A row of the text with its part of the margin beside it. With no margin it is the row alone.
struct ReadNoteMarginRow: ViewModifier {
    let row: ReadItemID
    let margin: ReadNoteMarginModel
    /// Nil while the reader shows no margin.
    let columns: ReadNoteMarginColumns?
    let strings: ReadText

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { margin.setRowHeight($0, for: row) }
            .padding(.bottom, columns == nil ? 0 : overflow)
            .padding(.trailing, columns.map { ReadNoteMarginColumns.gap + $0.noteWidth } ?? 0)
            .overlay(alignment: .topTrailing) {
                if let columns, let chapter = row.chapter {
                    notes(in: chapter)
                        .frame(width: columns.noteWidth)
                }
            }
    }

    /// The chapter's last row ends below its notes, so they never run into the next chapter's.
    private var overflow: CGFloat {
        guard case let .end(chapter) = row else { return 0 }
        return margin.overflows[chapter, default: 0]
    }

    @ViewBuilder
    private func notes(in chapter: ReadChapterKey) -> some View {
        if case .header = row {
            if margin.chaptersWithNotes.contains(chapter) {
                ReadNoteMarginTitle(strings: VerseNoteText(localization: strings.localization))
            }
        } else {
            sliced(margin.notes(beside: row).slices, in: chapter)
        }
    }

    @ViewBuilder
    private func sliced(_ slices: [ReadNoteMarginSlice], in chapter: ReadChapterKey) -> some View {
        if !slices.isEmpty {
            // Takes the row's height whatever the notes', and cuts them there: the rows around draw the rest.
            Color.clear
                .overlay(alignment: .topLeading) {
                    ZStack(alignment: .topLeading) {
                        ForEach(slices) { slice in
                            ReadMarginNote(
                                note: slice.note,
                                shapes: margin.drawingShapes(of: slice.note),
                                strings: VerseNoteText(localization: strings.localization),
                                onTap: { margin.open(slice.note, in: chapter) }
                            )
                            .fixedSize(horizontal: false, vertical: true)
                            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
                                margin.setNoteHeight(height, for: slice.note, in: chapter)
                            }
                            .offset(y: slice.offset)
                            // One note for VoiceOver, whatever the rows it runs beside.
                            .accessibilityHidden(!slice.isStart)
                        }
                    }
                }
                .clipped()
        }
    }
}

/// Names the margin beside the chapter's big number.
private struct ReadNoteMarginTitle: View {
    let strings: VerseNoteText

    var body: some View {
        Label(strings.text("margin_title"), systemImage: "pencil.line")
            .textCase(.uppercase)
            .font(.caption2.weight(.semibold))
            .tracking(0.6)
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 56)
            .accessibilityAddTraits(.isHeader)
    }
}

/// A note beside its verse, read-only: what was typed and what was written by hand on another device. A click opens it.
private struct ReadMarginNote: View {
    private static let textLineLimit = 6
    private static let maxDrawingHeight: CGFloat = 240

    let note: MarginNoteUiModel
    let shapes: NoteDrawingShapeCache
    let strings: VerseNoteText
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            VStack(alignment: .leading, spacing: 4) {
                Text(strings.format("margin_verses", verses))
                    .font(.caption.weight(.semibold))
                if !note.typedText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    Text(note.typedText)
                        .font(.callout)
                        .lineLimit(Self.textLineLimit)
                }
                NoteDrawingPreview(drawing: note.noteDrawing, status: note.drawingStatus, strings: strings, shapes: shapes)
                    // At its own height first, so that a tall drawing is cut rather than made smaller.
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxHeight: Self.maxDrawingHeight, alignment: .topLeading)
                    .clipped()
            }
            .foregroundStyle(.secondary)
            .multilineTextAlignment(.leading)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, 8)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityHint(strings.text("edit_title"))
    }

    private var verses: String {
        NativeVerseReferences.shared.getVerseNumbersLabel(verseNumbers: note.verseNumbers)
    }
}
#endif
