import Shared
import SwiftUI

/// A row of the text with its part of the margin beside it. With no margin it is the row alone.
///
/// A Mac's row draws the notes' part itself. Where the margin is written on, its canvases are in `ReadNoteMarginLayer`
/// over all of the rows, and the row only makes room for them and tells where it is.
struct ReadNoteMarginRow: ViewModifier {
    let row: ReadItemID
    let margin: ReadNoteMarginModel
    /// Nil while the reader shows no margin.
    let columns: ReadNoteMarginColumns?
    let strings: ReadText

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { margin.setRowHeight($0, for: row) }
            #if os(iOS)
            .onGeometryChange(for: CGFloat.self) { geometry in
                geometry.frame(in: .named(ReadNoteMarginLayer.space)).minY
            } action: { margin.setRowTop($0, for: row) }
            .onAppear { margin.rowDidAppear(row) }
            .onDisappear { margin.rowDidDisappear(row) }
            #endif
            .padding(.bottom, overflow)
            .padding(.trailing, columns.map { $0.gap + $0.noteWidth } ?? 0)
            .overlay(alignment: .topTrailing) {
                if let columns, let chapter = row.chapter {
                    notes(in: chapter)
                        .frame(width: columns.noteWidth)
                }
            }
    }

    /// The chapter's last row ends below its notes, so they never run into the next chapter's.
    private var overflow: CGFloat {
        guard case let .end(chapter) = row, margin.keepsRoom else { return 0 }
        return margin.overflows[chapter, default: 0]
    }

    @ViewBuilder
    private func notes(in chapter: ReadChapterKey) -> some View {
        if case .header = row {
            #if os(iOS)
            ReadNoteMarginTitle(strings: VerseNoteText(localization: strings.localization))
            #else
            if margin.chaptersWithNotes.contains(chapter) {
                ReadNoteMarginTitle(strings: VerseNoteText(localization: strings.localization))
            }
            #endif
        } else {
            #if os(macOS)
            sliced(margin.notes(beside: row).slices, in: chapter)
            #endif
        }
    }

    #if os(macOS)
    @ViewBuilder
    private func sliced(_ slices: [ReadNoteMarginSlice], in chapter: ReadChapterKey) -> some View {
        if !slices.isEmpty {
            // Takes the row's height whatever the notes', and cuts them there: the rows around draw the rest.
            Color.clear
                .overlay(alignment: .topLeading) {
                    ZStack(alignment: .topLeading) {
                        ForEach(slices) { slice in
                            if let note = slice.cell.note {
                                ReadMarginNote(
                                    note: note,
                                    shapes: margin.drawingShapes(of: note),
                                    strings: VerseNoteText(localization: strings.localization),
                                    onTap: { margin.open(note, in: chapter) }
                                )
                                .fixedSize(horizontal: false, vertical: true)
                                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
                                    margin.setNoteHeight(height, for: slice.cell, in: chapter)
                                }
                                .offset(y: slice.offset)
                                // One note for VoiceOver, whatever the rows it runs beside.
                                .accessibilityHidden(!slice.isStart)
                            }
                        }
                    }
                }
                .clipped()
        }
    }
    #endif
}

/// Names the margin beside the chapter's big number.
private struct ReadNoteMarginTitle: View {
    private static var key: String {
        #if os(iOS)
        "margin_title_writable"
        #else
        "margin_title"
        #endif
    }

    let strings: VerseNoteText

    var body: some View {
        Label(strings.text(Self.key), systemImage: "pencil.line")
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
struct ReadMarginNote: View {
    private static let textLineLimit = 6
    private static let maxDrawingHeight: CGFloat = 240

    let note: MarginNoteUiModel
    let shapes: NoteDrawingShapeCache
    let strings: VerseNoteText
    /// Not where the drawing is on a canvas under the note.
    var isDrawingShown = true
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            VStack(alignment: .leading, spacing: 4) {
                Text(strings.marginVerses(of: note))
                    .font(.caption.weight(.semibold))
                if note.hasTypedText {
                    Text(note.typedText)
                        .font(.callout)
                        .lineLimit(Self.textLineLimit)
                }
                if isDrawingShown {
                    NoteDrawingPreview(
                        drawing: note.noteDrawing,
                        status: note.drawingStatus,
                        strings: strings,
                        shapes: shapes
                    )
                    // At its own height first, so that a tall drawing is cut rather than made smaller.
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxHeight: Self.maxDrawingHeight, alignment: .topLeading)
                    .clipped()
                }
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
}

extension MarginNoteUiModel {
    var hasTypedText: Bool {
        !typedText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }
}

extension VerseNoteText {
    /// The verses a note of the margin is about, as "v. 3-5".
    func marginVerses(of note: MarginNoteUiModel) -> String {
        format("margin_verses", NativeVerseReferences.shared.getVerseNumbersLabel(verseNumbers: note.verseNumbers))
    }
}

/// Tells the margin whether the chapters keep the room of their notes.
///
/// A view of its own, so that the panel coming and going updates only it and not the whole text.
struct ReadNoteMarginRoomKeeper: View {
    let model: ReadScreenModel
    let margin: ReadNoteMarginModel
    let isTurnedOff: Bool
    /// Whether the margin fits beside the text as wide as the reader is now.
    let hasPlace: Bool
    let textWidth: CGFloat
    let textInset: CGFloat

    var body: some View {
        Color.clear
            .onChange(of: keepsRoom, initial: true) { _, keepsRoom in margin.keepsRoom = keepsRoom }
    }

    private var keepsRoom: Bool {
        guard !isTurnedOff else { return false }
        let page = model.pageWithSelectionPanel
        return hasPlace || page?.fitsNoteMargin(textWidth: textWidth, textInset: textInset) == true
    }
}
