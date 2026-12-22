import Observation
import Shared
import SwiftUI

/// The notes beside one row. Each row has its own, so a note that moves redraws only the rows it is beside.
@Observable
final class ReadNoteMarginRowNotes {
    fileprivate(set) var slices: [ReadNoteMarginSlice] = []
}

/// What decides whether the chapters keep the room of their notes.
struct ReadNoteMarginRoom: Equatable {
    let isTurnedOff: Bool
    let hasPlace: Bool
    let isSelecting: Bool
    let readerWidth: CGFloat
}

/// The margin's notes, one shared ViewModel for each loaded chapter, and where each goes beside the text. On a Mac they
/// are only read; elsewhere every verse has a place to write in (`ReadNoteMarginWriting`).
@Observable
final class ReadNoteMarginModel {
    /// The chapters with notes in the margin, whose verses need no mark for them.
    private(set) var chaptersWithNotes: Set<ReadChapterKey> = []
    /// How far each chapter's notes reach past its last row, which then ends lower.
    private(set) var overflows: [ReadChapterKey: CGFloat] = [:]
    /// Whether the chapters end below their notes, as they do beside the margin and while a selection hides it.
    private(set) var keepsRoom = false

    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var rowNotes: [ReadItemID: ReadNoteMarginRowNotes] = [:]
    @ObservationIgnored private var margins: [ReadChapterKey: ChapterMargin] = [:]
    @ObservationIgnored private var rows: [ReadChapterKey: [ReadItemID]] = [:]
    // Kept while the margin is hidden: a row tells its height only as it changes.
    @ObservationIgnored private var rowHeights: [ReadItemID: CGFloat] = [:]
    @ObservationIgnored private var headingHeights: [ReadItemID: CGFloat] = [:]
    /// Of all of a note on a Mac; elsewhere of what stands over its writing.
    @ObservationIgnored private var noteHeights: [ReadNoteMarginCellID: CGFloat] = [:]
    /// One for each note, whose rows all draw the same drawing.
    @ObservationIgnored private var drawingShapes: [String: NoteDrawingShapeCache] = [:]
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
    @ObservationIgnored var onWritingChange: (_ isWriting: Bool) -> Void = { _ in }
    #endif

    /// Follows the notes of `chapters`, whose text is `rows`, and lets go of those of any other.
    func show(_ chapters: [ReadChapterUiModel], rows: [ReadRow]) {
        self.rows = Dictionary(grouping: rows.map(\.id).filter { $0.chapter != nil }) { $0.chapter! }
        let refs = Dictionary(
            chapters.map { (ReadChapterKey($0), $0.chapter) },
            uniquingKeysWith: { first, _ in first }
        )
        for (key, margin) in margins where refs[key] == nil {
            margin.connection.clear()
            margins[key] = nil
            #if os(iOS)
            writing.forget(key)
            #endif
            forget(margin.notes)
            layOut(key)
        }
        if !chapters.isEmpty {
            forgetRows(outside: refs)
        }
        for (key, chapter) in refs {
            if margins[key].map({ !chapter.isEqual($0.chapter) }) ?? true {
                follow(chapter, as: key)
            }
            layOut(key)
        }
    }

    func hide() {
        show([], rows: [])
    }

    /// The selection panel takes the margin's place only for a moment: without the room under the chapter before it, the
    /// verse just tapped would jump up. The selection ends before its panel leaves, so the room stays until the reader
    /// gets another width with no place for the margin, as when it is rotated.
    func updateRoom(from old: ReadNoteMarginRoom, to new: ReadNoteMarginRoom) {
        let isPanelOpening = old.hasPlace && new.isSelecting
        let staysHidden = !new.hasPlace && !isPanelOpening && new.readerWidth != old.readerWidth
        let keepsRoom = !new.isTurnedOff && !staysHidden && (new.hasPlace || self.keepsRoom)
        if self.keepsRoom != keepsRoom { self.keepsRoom = keepsRoom }
    }

    /// Whether the margin follows its chapters while the reader has no room for it. What is written on may only be out
    /// of sight for a moment, as while verses are selected, and its undo would go with its canvas.
    var isKeptWhileHidden: Bool {
        #if os(iOS)
        !margins.isEmpty
        #else
        keepsRoom
        #endif
    }

    func notes(beside row: ReadItemID) -> ReadNoteMarginRowNotes {
        if let notes = rowNotes[row] { return notes }
        let notes = ReadNoteMarginRowNotes()
        rowNotes[row] = notes
        return notes
    }

    func drawingShapes(of note: MarginNoteUiModel) -> NoteDrawingShapeCache {
        if let shapes = drawingShapes[note.noteId] { return shapes }
        let shapes = NoteDrawingShapeCache()
        drawingShapes[note.noteId] = shapes
        return shapes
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

    private func forget(_ notes: [MarginNoteUiModel]) {
        for note in notes {
            noteHeights[.note(note.noteId)] = nil
            drawingShapes[note.noteId] = nil
        }
    }

    /// Their rows are gone, and tell their heights again if they come back.
    private func forgetRows(outside chapters: [ReadChapterKey: ChapterRef]) {
        func isLoaded(_ row: ReadItemID) -> Bool {
            row.chapter.map { chapters[$0] != nil } ?? false
        }
        rowHeights = rowHeights.filter { isLoaded($0.key) }
        headingHeights = headingHeights.filter { isLoaded($0.key) }
        rowNotes = rowNotes.filter { isLoaded($0.key) }
        #if os(iOS)
        lastRowTops = lastRowTops.filter { isLoaded($0.key) }
        #endif
    }

    /// In place of the same chapter in another Bible version, whose notes stay until this one's are read: without them
    /// the text would move to the middle and back.
    private func follow(_ chapter: ChapterRef, as key: ReadChapterKey) {
        let previous = margins[key]
        previous?.connection.clear()
        let connection = ViewModelConnection { try NativeViewModels.shared.createNoteMargin(chapter: chapter) }
        generation += 1
        #if os(iOS)
        // Writing on the other version's notes would put it in this one's.
        writing.forget(key)
        let keptNotes: [MarginNoteUiModel] = []
        #else
        let keptNotes = previous?.notes ?? []
        #endif
        margins[key] = ChapterMargin(
            chapter: chapter,
            connection: connection,
            generation: generation,
            isLoaded: false,
            notes: keptNotes
        )
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in
                    guard let self, state.isLoaded else { return }
                    let noteIds = Set(state.marginNotes.map(\.noteId))
                    forget(margins[key]?.notes.filter { !noteIds.contains($0.noteId) } ?? [])
                    margins[key]?.notes = state.marginNotes
                    margins[key]?.isLoaded = true
                    layOut(key)
                    #if os(iOS)
                    writing.receive(state.marginNotes, in: key)
                    #endif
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

    /// By the first of a note's verses this Bible version has, since some versions leave verses out.
    private func cells(
        of notes: [MarginNoteUiModel],
        beside rows: [ReadItemID],
        in chapter: ReadChapterKey
    ) -> [Int32: [ReadNoteMarginCell]] {
        #if os(iOS)
        guard margins[chapter]?.isLoaded == true else { return [:] }
        return writing.cells(of: notes, beside: rows, in: chapter)
        #else
        let shownVerses = rows.verseNumbers
        let cells = notes.compactMap { note in
            note.firstVerseNumber(in: shownVerses).map { number in
                ReadNoteMarginCell(id: .note(note.noteId), verseNumber: number, note: note)
            }
        }
        return Dictionary(grouping: cells, by: \.verseNumber)
        #endif
    }

    /// Writes only what changed, since the rows on screen read it.
    private func layOut(_ chapter: ReadChapterKey) {
        let marginNotes = margins[chapter]?.notes ?? []
        let chapterRows = rows[chapter] ?? []
        let cells = self.cells(of: marginNotes, beside: chapterRows, in: chapter)
        #if os(iOS)
        let noteHeights = noteHeights.merging(writing.roomHeights(for: cells.values.joined(), in: chapter)) { $0 + $1 }
        #endif
        let layout = ReadNoteMarginLayout(
            rows: cells.isEmpty ? [] : chapterRows,
            cells: cells,
            rowHeights: rowHeights,
            headingHeights: headingHeights,
            noteHeights: noteHeights,
            isWritable: Self.isWritable
        )
        for row in Set(layout.slices.keys).union(rowNotes.keys.filter { $0.chapter == chapter }) {
            let slices = layout.slices[row] ?? []
            let rowNotes = notes(beside: row)
            if rowNotes.slices != slices {
                rowNotes.slices = slices
            }
        }
        if chaptersWithNotes.contains(chapter) == marginNotes.isEmpty {
            if marginNotes.isEmpty {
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
        /// Whether the notes were read: before that nobody knows which verses have one.
        var isLoaded: Bool
        var notes: [MarginNoteUiModel]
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
            // Read first, so a row whose chapter gets its margin later is followed too.
            let slices = notes(beside: row).slices
            guard let chapter = row.chapter, let generation = margins[chapter]?.generation else { continue }
            for slice in slices where places[slice.id] == nil {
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

    var liveCanvases: NoteLiveCanvases {
        writing.liveCanvases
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
        // A stroke whose canvas went away mid-way may never tell its end.
        onWritingChange(false)
        writing.putToolsAway()
    }

    private func handle(_ change: ReadNoteMarginWriting.Change, in chapter: ReadChapterKey) {
        switch change {
        case .room:
            layOut(chapter)
        case let .stroke(isWriting):
            if isWriting { strokeCount += 1 }
            onWritingChange(isWriting)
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
    /// The verse the note stands beside: the first of its own that `shownVerses` has.
    func firstVerseNumber(in shownVerses: Set<Int32>) -> Int32? {
        verseNumbers.map(\.int32Value).filter(shownVerses.contains).min()
    }
}

extension [ReadItemID] {
    var verseNumbers: Set<Int32> {
        Set(compactMap { row in
            if case let .verse(_, number) = row { number } else { nil }
        })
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
