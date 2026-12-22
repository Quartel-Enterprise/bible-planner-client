#if os(macOS)
import Shared
import SwiftUI

/// How a chapter's text and its margin share a wide window: the text keeps its full width in the middle, and moves
/// left only as much as the narrowest margin needs.
struct ReadNoteMarginColumns: Equatable {
    /// From the text's edge to the notes.
    static let gap: CGFloat = 24
    /// The room beside the text a margin needs: its gap, its narrowest notes and the window's edge.
    private static let minSpace: CGFloat = 220
    private static let edge: CGFloat = 16
    private static let maxNoteWidth: CGFloat = 280

    let leading: CGFloat
    let noteWidth: CGFloat

    /// Nil where the text and the margin don't fit side by side.
    init?(readerWidth: CGFloat, textWidth: CGFloat, textInset: CGFloat) {
        guard readerWidth >= textInset + textWidth + Self.minSpace else { return nil }
        let space = max((readerWidth - textWidth) / 2, Self.minSpace)
        leading = (readerWidth - textWidth - space).rounded()
        noteWidth = min(space - Self.gap - Self.edge, Self.maxNoteWidth).rounded()
    }
}

/// The part of a note one row of the text draws beside itself.
struct ReadNoteMarginSlice: Identifiable, Equatable {
    let note: MarginNoteUiModel
    /// The note's top from the row's: negative in the rows below the one it starts at.
    let offset: CGFloat
    /// Whether the note's top is beside this row, which is true of one row only.
    let isStart: Bool

    var id: String {
        note.noteId
    }

    static func == (lhs: ReadNoteMarginSlice, rhs: ReadNoteMarginSlice) -> Bool {
        lhs.note === rhs.note && lhs.offset == rhs.offset && lhs.isStart == rhs.isStart
    }
}

/// Where a chapter's notes go: each beside its verse, or under the note before it when that one is longer than its
/// verse.
///
/// Why slices: the text is a lazy list, which drops a row once it leaves the screen and everything drawn over it with
/// it. A drawing is often taller than its verse, so every row a note runs beside draws its own part of it.
struct ReadNoteMarginLayout {
    /// The room between two notes that would touch.
    private static let noteGap: CGFloat = 16

    private(set) var slices: [ReadItemID: [ReadNoteMarginSlice]] = [:]
    /// How far the notes reach past the chapter's last row.
    private(set) var overflow: CGFloat = 0

    init(
        rows: [ReadItemID],
        notes: [MarginNoteUiModel],
        rowHeights: [ReadItemID: CGFloat],
        headingHeights: [ReadItemID: CGFloat],
        noteHeights: [String: CGFloat]
    ) {
        let shownVerses = Set(rows.compactMap { row -> Int32? in
            if case let .verse(_, number) = row { number } else { nil }
        })
        // Beside the first of its verses this Bible version has: some versions leave verses out.
        let notesByVerse = Dictionary(grouping: notes) { note in
            note.verseNumbers.map(\.int32Value).filter(shownVerses.contains).min()
        }
        /// The notes that reach the row, by where each starts and ends from its top.
        var reaching: [(note: MarginNoteUiModel, top: CGFloat, bottom: CGFloat)] = []
        var freeFrom: CGFloat = 0
        for row in rows {
            if case let .verse(_, number) = row, let starting = notesByVerse[number] {
                for note in starting {
                    let top = max(freeFrom, headingHeights[row] ?? 0)
                    // Not measured yet: it draws once in its own row, which measures it.
                    let height = noteHeights[note.noteId] ?? 0
                    reaching.append((note, top, top + height))
                    freeFrom = top + height + Self.noteGap
                }
            }
            if !reaching.isEmpty {
                // The last row makes room for every note that runs past it.
                let end = row == rows.last ? .infinity : rowHeights[row] ?? .infinity
                slices[row] = reaching.map { reached in
                    ReadNoteMarginSlice(
                        note: reached.note,
                        offset: reached.top,
                        isStart: reached.top >= 0 && reached.top < end
                    )
                }
            }
            guard let height = rowHeights[row] else {
                // A row the list never showed, as above a verse the reader opened at: what is above it is unknown.
                reaching = []
                freeFrom = 0
                continue
            }
            reaching = reaching
                .map { (note: $0.note, top: $0.top - height, bottom: $0.bottom - height) }
                .filter { $0.bottom > 0 }
            freeFrom = max(freeFrom - height, 0)
        }
        overflow = reaching.map(\.bottom).max() ?? 0
    }
}
#endif
