#if os(iOS)
import PencilKit
import Shared
import SwiftUI

/// The canvases of the reader's margin, one for each verse on screen and each note there, and their one tool picker.
///
/// A verse with no note has an empty canvas. Its first stroke starts a note, which the shared ViewModel then lists:
/// that note keeps the verse's canvas, so nothing moves under the Pencil.
final class ReadNoteMarginWriting {
    enum Change {
        /// The writing takes another height.
        case room
        /// A stroke starts or ends.
        case stroke(isWriting: Bool)
        case drawing(noteId: String?, verseNumber: Int32, drawing: NoteDrawing)
        case tap(noteId: String)
    }

    /// Kept under the writing for its next line, which then goes to the same note rather than to the next verse's.
    private static let nextLineHeight: CGFloat = 44
    /// Less under a typed note with no writing yet, so the note after it stays closer to its verse.
    private static let firstLineHeight: CGFloat = 32
    /// A hand resting beside the Pencil is no tap on a note.
    private static let palmInterval: TimeInterval = 1

    /// Made with the first canvas: SwiftUI builds the reader's margin model each time it builds the view that keeps it,
    /// and keeps only the first, and an iPhone or an iPad held upright never writes in a margin.
    private lazy var picker = NoteToolPicker.make()
    let liveCanvases = NoteLiveCanvases()
    private var surfaces: [ReadNoteMarginCellID: Surface] = [:]
    /// Of the canvases let go of too, so the notes under one stay where they are.
    private var inkHeights: [ReadChapterKey: [ReadNoteMarginCellID: CGFloat]] = [:]
    /// The notes started in the margin, by their ids.
    private var startedNotes: [String: ReadNoteMarginCellID] = [:]
    /// The notes erased here, by verse. A note goes with its last stroke, but its canvas stays beside the verse, so the
    /// erasing can be undone. The strokes then bring the note back by the same id.
    private var erasedNotes: [ReadItemID: [ReadNoteMarginCellID]] = [:]
    private var isWriting = false
    private var lastWrittenAt = Date.distantPast

    private final class Surface {
        let canvas: NoteCanvasModel
        let chapter: ReadChapterKey
        let verseNumber: Int32

        init(canvas: NoteCanvasModel, chapter: ReadChapterKey, verseNumber: Int32) {
            self.canvas = canvas
            self.chapter = chapter
            self.verseNumber = verseNumber
        }
    }

    /// The chapter's notes and the room beside its other verses, by verse.
    func cells(
        of notes: [MarginNoteUiModel],
        beside rows: [ReadItemID],
        in chapter: ReadChapterKey
    ) -> [Int32: [ReadNoteMarginCell]] {
        matchStartedNotes(notes, in: chapter)
        keepErasedNotes(besides: notes, in: chapter)
        let shownVerses = rows.verseNumbers
        let noteCells = notes.compactMap { note in
            note.firstVerseNumber(in: shownVerses).map { number in
                ReadNoteMarginCell(id: id(of: note), verseNumber: number, note: note)
            }
        }
        var cells = Dictionary(grouping: noteCells, by: \.verseNumber)
        for case let .verse(_, number) in rows {
            let row = ReadItemID.verse(chapter, number)
            let blankIDs = erasedNotes[row] ?? (cells[number] == nil ? [.verse(row)] : [])
            cells[number, default: []] += blankIDs.map { ReadNoteMarginCell(id: $0, verseNumber: number, note: nil) }
        }
        return cells
    }

    /// Shows on the canvases what the notes hold, only as the notes change and once `cells` matched them: a canvas
    /// takes a verse with no note for the answer to its own erasing.
    func receive(_ notes: [MarginNoteUiModel], in chapter: ReadChapterKey) {
        let drawings = Dictionary(notes.map { (id(of: $0), $0.noteDrawing) }, uniquingKeysWith: { first, _ in first })
        for (id, surface) in surfaces where surface.chapter == chapter {
            surface.canvas.receiveWhileWriting(drawings[id] ?? nil)
        }
    }

    /// How much each note's writing takes, with the room for its next line.
    func roomHeights(
        for cells: some Sequence<ReadNoteMarginCell>,
        in chapter: ReadChapterKey
    ) -> [ReadNoteMarginCellID: CGFloat] {
        var heights: [ReadNoteMarginCellID: CGFloat] = [:]
        for cell in cells where cell.hasOwnRoom && cell.note?.isDrawingEditable ?? true {
            let inkHeight = inkHeights[chapter]?[cell.id] ?? 0
            heights[cell.id] = inkHeight + (inkHeight > 0 ? Self.nextLineHeight : Self.firstLineHeight)
        }
        return heights
    }

    func canvas(
        for cell: ReadNoteMarginCell,
        in chapter: ReadChapterKey,
        onChange: @escaping (Change) -> Void
    ) -> NoteCanvasModel {
        if let surface = surfaces[cell.id] { return surface.canvas }
        let canvas = NoteCanvasModel(marginPicker: picker)
        surfaces[cell.id] = Surface(canvas: canvas, chapter: chapter, verseNumber: cell.verseNumber)
        canvas.onDrawingChange = { [weak self] drawing in
            let noteId = self?.noteId(of: cell.id)
            onChange(.drawing(noteId: noteId, verseNumber: cell.verseNumber, drawing: drawing))
        }
        canvas.onWritingChange = { [weak self] isWriting in
            self?.isWriting = isWriting
            self?.lastWrittenAt = .now
            onChange(.stroke(isWriting: isWriting))
        }
        canvas.canvas.onTap = { [weak self] in
            guard let self, !isWriting, lastWrittenAt.distance(to: .now) > Self.palmInterval else { return }
            putToolsAway()
            if let noteId = noteId(of: cell.id) { onChange(.tap(noteId: noteId)) }
        }
        canvas.canvas.onInkHeightChange = { [weak self] height in
            guard let self, inkHeights[chapter]?[cell.id] ?? 0 != height else { return }
            inkHeights[chapter, default: [:]][cell.id] = height
            // Told while the canvas lays itself out, when SwiftUI's state can't change.
            DispatchQueue.main.async { onChange(.room) }
        }
        canvas.receive(cell.note?.noteDrawing)
        return canvas
    }

    /// A canvas is heavy to keep for each verse gone by, and one that would come back the same loses nothing.
    func releaseIfUnused(_ id: ReadNoteMarginCellID) {
        guard let canvas = surfaces[id]?.canvas, canvas.isAsStored else { return }
        remove(id)
    }

    func forget(_ chapter: ReadChapterKey) {
        for (id, surface) in surfaces where surface.chapter == chapter {
            remove(id)
        }
        inkHeights[chapter] = nil
        startedNotes = startedNotes.filter { $0.value.verseRow?.chapter != chapter }
        erasedNotes = erasedNotes.filter { $0.key.chapter != chapter }
    }

    func discardStrokes(beside row: ReadItemID) {
        for id in [.verse(row)] + erasedNotes[row, default: []] {
            surfaces[id]?.canvas.discardStrokes()
        }
        putToolsAway()
    }

    func putToolsAway() {
        for surface in surfaces.values where surface.canvas.canvas.isFirstResponder {
            surface.canvas.canvas.resignFirstResponder()
        }
    }

    private func remove(_ id: ReadNoteMarginCellID) {
        surfaces.removeValue(forKey: id)?.canvas.leavePicker()
    }

    /// A note nobody knew, of a verse whose canvas has strokes in no note yet, is the one those strokes started.
    private func matchStartedNotes(_ notes: [MarginNoteUiModel], in chapter: ReadChapterKey) {
        let noteIds = Set(notes.map(\.noteId))
        startedNotes = startedNotes.filter { $0.value.verseRow?.chapter != chapter || noteIds.contains($0.key) }
        for note in notes where startedNotes[note.noteId] == nil && note.verseNumbers.count == 1 {
            let id = ReadNoteMarginCellID.verse(.verse(chapter, note.verseNumbers[0].int32Value))
            guard let canvas = surfaces[id]?.canvas, !canvas.isEmpty, !startedNotes.values.contains(id) else {
                continue
            }
            startedNotes[note.noteId] = id
        }
    }

    private func keepErasedNotes(besides notes: [MarginNoteUiModel], in chapter: ReadChapterKey) {
        let noteIds = Set(notes.map(\.noteId))
        var erased: [(noteId: String, verseNumber: Int32)] = []
        for (id, surface) in surfaces where surface.chapter == chapter {
            guard case let .note(noteId) = id, !noteIds.contains(noteId) else { continue }
            guard surface.canvas.isEmpty, surface.canvas.canUndo else { continue }
            erased.append((noteId, surface.verseNumber))
        }
        erasedNotes = erasedNotes.filter { $0.key.chapter != chapter }
        for note in erased.sorted(by: { $0.noteId < $1.noteId }) {
            erasedNotes[.verse(chapter, note.verseNumber), default: []].append(.note(note.noteId))
        }
    }

    private func id(of note: MarginNoteUiModel) -> ReadNoteMarginCellID {
        startedNotes[note.noteId] ?? .note(note.noteId)
    }

    private func noteId(of id: ReadNoteMarginCellID) -> String? {
        switch id {
        case let .note(noteId): noteId
        case .verse: startedNotes.first { $0.value == id }?.key
        }
    }
}

private extension ReadNoteMarginCellID {
    var verseRow: ReadItemID? {
        if case let .verse(row) = self { row } else { nil }
    }
}
#endif
