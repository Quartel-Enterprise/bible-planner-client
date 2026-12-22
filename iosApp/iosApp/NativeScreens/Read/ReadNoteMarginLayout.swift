import Shared
import SwiftUI

/// How a chapter's text and its margin share a window.
struct ReadNoteMarginColumns: Equatable {
    /// The room beside the text a margin needs: its gap, its narrowest notes and the window's edge.
    private static let minSpace: CGFloat = 220
    private static let textGap: CGFloat = 24
    private static let edge: CGFloat = 16
    private static let maxNoteWidth: CGFloat = 280

    let leading: CGFloat
    let textWidth: CGFloat
    /// From the text's edge to the notes.
    let gap: CGFloat
    let noteWidth: CGFloat

    #if os(macOS)
    /// The text keeps its full width in the middle, and moves left only as much as the narrowest margin needs. Nil
    /// where the text and the margin don't fit side by side.
    init?(readerWidth: CGFloat, textWidth: CGFloat, textInset: CGFloat) {
        guard readerWidth >= textInset + textWidth + Self.minSpace else { return nil }
        let space = max((readerWidth - textWidth) / 2, Self.minSpace)
        self.init(readerWidth: readerWidth, textWidth: textWidth, space: space)
    }
    #else
    /// The text stays in the middle, where it is with no margin, so an iPad held upright has none. Nil where the room
    /// beside it is too little to write in.
    init?(readerWidth: CGFloat, textWidth: CGFloat) {
        let space = (readerWidth - textWidth) / 2
        guard space >= Self.minSpace else { return nil }
        self.init(readerWidth: readerWidth, textWidth: textWidth, space: space)
    }

    /// An open iPhone Duo: the text on the left of the fold, and the margin as a page of its own on the right.
    init(readerWidth: CGFloat, fold: CGRect, textWidth: CGFloat, textInset: CGFloat) {
        leading = textInset
        self.textWidth = max(min(textWidth, fold.minX - 2 * textInset), 0)
        gap = fold.maxX + textInset - leading - self.textWidth
        noteWidth = max(readerWidth - fold.maxX - 2 * textInset, 0)
    }
    #endif

    private init(readerWidth: CGFloat, textWidth: CGFloat, space: CGFloat) {
        self.textWidth = textWidth
        leading = (readerWidth - textWidth - space).rounded()
        gap = Self.textGap
        noteWidth = min(space - Self.textGap - Self.edge, Self.maxNoteWidth).rounded()
    }
}

/// The page the reader shares with the verse selection panel, which has the margin's place while it is there.
struct ReaderPageWithPanel: Equatable {
    let width: CGFloat
    /// Whether the panel is on the other side of an open iPhone Duo's fold, where the margin is a page of its own.
    let hasFold: Bool

    /// Whether the margin has a place once the panel leaves.
    func fitsNoteMargin(textWidth: CGFloat, textInset: CGFloat) -> Bool {
        #if os(iOS)
        hasFold || ReadNoteMarginColumns(readerWidth: width, textWidth: textWidth) != nil
        #else
        ReadNoteMarginColumns(readerWidth: width, textWidth: textWidth, textInset: textInset) != nil
        #endif
    }
}

/// Where in the margin something is written: on a note, or beside a verse with none. A note started in the margin
/// keeps the place of its verse, so what is being written on never moves to another one.
enum ReadNoteMarginCellID: Hashable {
    case note(String)
    case verse(ReadItemID)
}

/// One place of the margin: a note, or the room to write one beside its verse.
struct ReadNoteMarginCell: Identifiable, Equatable {
    let id: ReadNoteMarginCellID
    let verseNumber: Int32
    let note: MarginNoteUiModel?

    /// Whether it has room of its own, and not only what the notes before it leave: a note, or the canvas of one just
    /// erased, which can still be undone.
    var hasOwnRoom: Bool {
        if case .note = id { true } else { note != nil }
    }

    static func == (lhs: ReadNoteMarginCell, rhs: ReadNoteMarginCell) -> Bool {
        lhs.id == rhs.id && lhs.verseNumber == rhs.verseNumber && lhs.note === rhs.note
    }
}

/// The part of a cell beside one row of the text.
struct ReadNoteMarginSlice: Identifiable, Equatable {
    let cell: ReadNoteMarginCell
    /// The cell's top from the row's: negative in the rows below the one it starts at.
    let offset: CGFloat
    /// The whole cell's, not the part beside this row.
    let height: CGFloat
    /// Whether the cell's top is beside this row, which is true of one row only.
    let isStart: Bool

    var id: ReadNoteMarginCellID {
        cell.id
    }
}

/// Where a chapter's cells go: each beside its verse, or under the note before it when that one is longer than its
/// verse. A verse with no note gives what the notes before it leave of its row.
///
/// Why slices: the text is a lazy list, which drops a row once it leaves the screen and everything drawn over it with
/// it. A drawing is often taller than its verse, so every row a note runs beside knows its own part of it.
struct ReadNoteMarginLayout {
    /// The room between two notes that would touch.
    private static let noteGap: CGFloat = 16
    /// The least room worth writing in.
    private static let minBlankHeight: CGFloat = 24

    private(set) var slices: [ReadItemID: [ReadNoteMarginSlice]] = [:]
    /// How far the notes reach past the chapter's last row.
    private(set) var overflow: CGFloat = 0

    /// `isWritable` leaves no part of the margin that can't be written on: a verse's last note goes on to the end of
    /// its row, and the notes touch, since each already ends with room for its next line.
    init(
        rows: [ReadItemID],
        cells: [Int32: [ReadNoteMarginCell]],
        rowHeights: [ReadItemID: CGFloat],
        headingHeights: [ReadItemID: CGFloat],
        noteHeights: [ReadNoteMarginCellID: CGFloat],
        isWritable: Bool
    ) {
        /// The cells that reach the row, by where each starts and ends from its top.
        var reaching: [(cell: ReadNoteMarginCell, top: CGFloat, bottom: CGFloat)] = []
        var freeFrom: CGFloat = 0
        for row in rows {
            if case let .verse(_, number) = row, let starting = cells[number] {
                for cell in starting {
                    let top = max(freeFrom, headingHeights[row] ?? 0)
                    guard cell.hasOwnRoom else {
                        guard let rowHeight = rowHeights[row], rowHeight - top >= Self.minBlankHeight else { continue }
                        reaching.append((cell, top, rowHeight))
                        freeFrom = rowHeight
                        continue
                    }
                    // Not measured yet: it draws once in its own row, which measures it.
                    var bottom = top + (noteHeights[cell.id] ?? 0)
                    freeFrom = bottom + (isWritable ? 0 : Self.noteGap)
                    if isWritable, cell == starting.last, let rowHeight = rowHeights[row] {
                        bottom = max(bottom, rowHeight)
                    }
                    reaching.append((cell, top, bottom))
                }
            }
            if !reaching.isEmpty {
                // The last row makes room for every note that runs past it.
                let end = row == rows.last ? .infinity : rowHeights[row] ?? .infinity
                slices[row] = reaching.map { reached in
                    ReadNoteMarginSlice(
                        cell: reached.cell,
                        offset: reached.top,
                        height: reached.bottom - reached.top,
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
                .map { (cell: $0.cell, top: $0.top - height, bottom: $0.bottom - height) }
                .filter { $0.bottom > 0 }
            freeFrom = max(freeFrom - height, 0)
        }
        overflow = reaching.map(\.bottom).max() ?? 0
    }
}
