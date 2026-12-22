import Observation
import Shared
import SwiftUI

/// The margin's notes, one shared ViewModel for each loaded chapter, and where each goes beside the text. On a Mac they
/// are only read; elsewhere every verse has a place to write in (`ReadNoteMarginWriting`).
@Observable
final class ReadNoteMarginModel {
    private(set) var slices: [ReadItemID: [ReadNoteMarginSlice]] = [:]
    /// The chapters with notes in the margin, whose verses need no mark for them.
    private(set) var chaptersWithNotes: Set<ReadChapterKey> = []
    /// How far each chapter's notes reach past its last row, which then ends lower.
    private(set) var overflows: [ReadChapterKey: CGFloat] = [:]

    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var margins: [ReadChapterKey: ChapterMargin] = [:]
    @ObservationIgnored private var rows: [ReadChapterKey: [ReadItemID]] = [:]
    // Kept while the margin is hidden: a row tells its height only as it changes.
    @ObservationIgnored private var rowHeights: [ReadItemID: CGFloat] = [:]
    @ObservationIgnored private var headingHeights: [ReadItemID: CGFloat] = [:]
    /// Of all of a note on a Mac; elsewhere of what stands over its writing.
    @ObservationIgnored private var noteHeights: [ReadNoteMarginCellID: CGFloat] = [:]
    #if os(iOS)
    /// Where the rows on screen start, in the text's own points.
    private(set) var rowTops: [ReadItemID: CGFloat] = [:]
    /// Where each row was last. One that comes back to the same place doesn't tell it again.
    @ObservationIgnored private var lastRowTops: [ReadItemID: CGFloat] = [:]
    /// How many views each row has on screen: as the text is built again, a new one can come before the old goes.
    @ObservationIgnored private var rowViews: [ReadItemID: Int] = [:]
    @ObservationIgnored private let writing = ReadNoteMarginWriting()
    /// Goes up as each stroke starts.
    private(set) var strokeCount = 0
    #endif

    /// Follows the notes of `chapters`, whose text is `rows`, and lets go of those of any other.
    func show(_ chapters: [ReadChapterUiModel], rows: [ReadRow]) {
        self.rows = Dictionary(grouping: rows.map(\.id).filter { $0.chapter != nil }) { $0.chapter! }
        let refs = Dictionary(chapters.map { (ReadChapterKey($0), $0.chapter) }, uniquingKeysWith: { first, _ in first })
        for (key, margin) in margins where refs[key].map({ !$0.isEqual(margin.chapter) }) ?? true {
            margin.connection.clear()
            margins[key] = nil
            #if os(iOS)
            writing.forget(key)
            #endif
            layOut(key)
        }
        for (key, chapter) in refs {
            if margins[key] == nil {
                follow(chapter, as: key)
            }
            layOut(key)
        }
    }

    func hide() {
        show([], rows: [])
    }

    func open(_ note: MarginNoteUiModel, in chapter: ReadChapterKey) {
        margins[chapter]?.connection.viewModel?.onEvent(event: NoteMarginUiEventOnNoteClick(noteId: note.noteId))
    }

    func setRowHeight(_ height: CGFloat, for row: ReadItemID) {
        set(height, in: \.rowHeights, for: row, chapter: row.chapter)
    }

    func setHeadingHeight(_ height: CGFloat, for row: ReadItemID) {
        // Most verses have no heading and say so with a 0, which changes nothing.
        guard headingHeights[row, default: 0] != height else { return }
        set(height, in: \.headingHeights, for: row, chapter: row.chapter)
    }

    func setNoteHeight(_ height: CGFloat, for cell: ReadNoteMarginCell, in chapter: ReadChapterKey) {
        set(height, in: \.noteHeights, for: cell.id, chapter: chapter)
    }

    private func set<Key>(
        _ height: CGFloat,
        in heights: ReferenceWritableKeyPath<ReadNoteMarginModel, [Key: CGFloat]>,
        for key: Key,
        chapter: ReadChapterKey?
    ) {
        guard self[keyPath: heights][key] != height else { return }
        self[keyPath: heights][key] = height
        // A chapter with no margin was laid out empty as it lost it, and the heights wait for it to come back.
        if let chapter, margins[chapter] != nil {
            layOut(chapter)
        }
    }

    private func follow(_ chapter: ChapterRef, as key: ReadChapterKey) {
        let connection = ViewModelConnection { try NativeViewModels.shared.createNoteMargin(chapter: chapter) }
        generation += 1
        margins[key] = ChapterMargin(chapter: chapter, connection: connection, generation: generation)
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in
                    self?.margins[key]?.notes = state.marginNotes
                    self?.layOut(key)
                },
            ]
        }
        #if os(iOS)
        connection.watch { viewModel in
            [
                viewModel.actionWatcher.observe { [weak self] action in
                    guard let discard = action as? NoteMarginUiActionDiscardStrokes else { return }
                    self?.writing.discardStrokes(beside: .verse(key, discard.verseNumber))
                    self?.layOut(key)
                },
            ]
        }
        #endif
    }

    /// Writes only what changed, since every row on screen reads this.
    private func layOut(_ chapter: ReadChapterKey) {
        let notes = margins[chapter]?.notes ?? []
        #if os(macOS)
        let cells = Dictionary(
            grouping: notes.map { note in
                ReadNoteMarginCell(id: .note(note.noteId), verseNumber: note.firstVerseNumber, note: note)
            },
            by: \.verseNumber
        )
        let noteHeights = noteHeights
        #else
        let cells = margins[chapter] == nil
            ? [:]
            : writing.cells(of: notes, beside: rows[chapter] ?? [], in: chapter)
        let noteHeights = noteHeights.merging(writing.roomHeights(for: cells.values.joined())) { $0 + $1 }
        #endif
        let layout = ReadNoteMarginLayout(
            rows: cells.isEmpty ? [] : rows[chapter] ?? [],
            cells: cells,
            rowHeights: rowHeights,
            headingHeights: headingHeights,
            noteHeights: noteHeights,
            isWritable: Self.isWritable
        )
        var newSlices = slices.filter { $0.key.chapter != chapter }
        newSlices.merge(layout.slices) { _, new in new }
        if newSlices != slices {
            slices = newSlices
        }
        if chaptersWithNotes.contains(chapter) == notes.isEmpty {
            if notes.isEmpty {
                chaptersWithNotes.remove(chapter)
            } else {
                chaptersWithNotes.insert(chapter)
            }
        }
        if overflows[chapter, default: 0] != layout.overflow {
            overflows[chapter] = layout.overflow
        }
    }

    private static var isWritable: Bool {
        #if os(iOS)
        true
        #else
        false
        #endif
    }

    private struct ChapterMargin {
        let chapter: ChapterRef
        let connection: ViewModelConnection<NoteMarginViewModel>
        /// Another for the same chapter in another Bible version, whose canvases are new ones.
        let generation: Int
        var notes: [MarginNoteUiModel] = []
    }
}

#if os(iOS)
/// The rows on screen, and the canvases beside them.
extension ReadNoteMarginModel {
    /// A cell in the text's own points.
    struct Place: Identifiable {
        let cell: ReadNoteMarginCell
        let chapter: ReadChapterKey
        let generation: Int
        let top: CGFloat
        let height: CGFloat

        var id: ID {
            ID(cell: cell.id, generation: generation)
        }

        struct ID: Hashable {
            let cell: ReadNoteMarginCellID
            let generation: Int
        }
    }

    /// The cells beside the rows on screen. One that starts above them is found from the part of it that is beside
    /// one, so it stays for as long as any of it can show.
    var places: [Place] {
        var places: [ReadNoteMarginCellID: Place] = [:]
        for (row, rowTop) in rowTops.sorted(by: { $0.value < $1.value }) {
            guard let chapter = row.chapter, let generation = margins[chapter]?.generation else { continue }
            for slice in slices[row] ?? [] where places[slice.id] == nil {
                places[slice.id] = Place(
                    cell: slice.cell,
                    chapter: chapter,
                    generation: generation,
                    top: rowTop + slice.offset,
                    height: slice.height
                )
            }
        }
        return places.values.sorted { $0.top < $1.top }
    }

    func setRowTop(_ top: CGFloat, for row: ReadItemID) {
        lastRowTops[row] = top
        guard rowTops[row] != top else { return }
        rowTops[row] = top
    }

    func rowDidAppear(_ row: ReadItemID) {
        rowViews[row, default: 0] += 1
        guard rowTops[row] == nil, let top = lastRowTops[row] else { return }
        rowTops[row] = top
    }

    func rowDidDisappear(_ row: ReadItemID) {
        let left = rowViews[row, default: 1] - 1
        rowViews[row] = left > 0 ? left : nil
        if left <= 0 { rowTops[row] = nil }
    }

    /// The canvas of a cell, made as it first shows.
    func canvas(for place: Place) -> NoteCanvasModel {
        writing.canvas(for: place.cell, in: place.chapter) { [weak self] change in
            self?.handle(change, in: place.chapter)
        }
    }

    /// Lets go of the canvas of a cell that left the screen, unless there is something on it.
    func leaveCanvas(of place: Place) {
        guard margins[place.chapter]?.generation == place.generation else { return }
        writing.releaseIfUnused(place.cell.id)
    }

    /// Puts the tools away, as the person goes back to reading.
    func endWriting() {
        writing.putToolsAway()
    }

    private func handle(_ change: ReadNoteMarginWriting.Change, in chapter: ReadChapterKey) {
        switch change {
        case .room:
            layOut(chapter)
        case .stroke:
            strokeCount += 1
        case let .drawing(noteId, verseNumber, drawing):
            margins[chapter]?.connection.viewModel?.onEvent(
                event: NoteMarginUiEventOnDrawingChange(noteId: noteId, verseNumber: verseNumber, noteDrawing: drawing)
            )
        case let .tap(noteId):
            guard let note = margins[chapter]?.notes.first(where: { $0.noteId == noteId }) else { return }
            open(note, in: chapter)
        }
    }
}
#endif

extension MarginNoteUiModel {
    /// The verse a note stands beside.
    var firstVerseNumber: Int32 {
        verseNumbers.map(\.int32Value).min() ?? 0
    }
}

extension ReadItemID {
    /// The chapter the row belongs to; none for the loading rows around the chapters.
    var chapter: ReadChapterKey? {
        switch self {
        case .loadingPrevious, .loadingNext: nil
        case let .header(chapter), let .study(chapter), let .end(chapter): chapter
        case let .verse(chapter, _): chapter
        }
    }
}
