#if os(macOS)
import Observation
import Shared
import SwiftUI

/// The margin's notes, one shared ViewModel for each loaded chapter, and where each goes beside the text.
@Observable
final class ReadNoteMarginModel {
    private(set) var slices: [ReadItemID: [ReadNoteMarginSlice]] = [:]
    /// The chapters with notes in the margin, whose verses need no mark for them.
    private(set) var chaptersWithNotes: Set<ReadChapterKey> = []
    /// How far each chapter's notes reach past its last row, which then ends lower.
    private(set) var overflows: [ReadChapterKey: CGFloat] = [:]

    @ObservationIgnored private var margins: [ReadChapterKey: ChapterMargin] = [:]
    @ObservationIgnored private var rows: [ReadChapterKey: [ReadItemID]] = [:]
    // Kept while the margin is hidden: a row tells its height only as it changes.
    @ObservationIgnored private var rowHeights: [ReadItemID: CGFloat] = [:]
    @ObservationIgnored private var headingHeights: [ReadItemID: CGFloat] = [:]
    @ObservationIgnored private var noteHeights: [String: CGFloat] = [:]

    /// Follows the notes of `chapters`, whose text is `rows`, and lets go of those of any other.
    func show(_ chapters: [ReadChapterUiModel], rows: [ReadRow]) {
        self.rows = Dictionary(grouping: rows.map(\.id).filter { $0.chapter != nil }) { $0.chapter! }
        let refs = Dictionary(chapters.map { (ReadChapterKey($0), $0.chapter) }, uniquingKeysWith: { first, _ in first })
        for (key, margin) in margins where refs[key] == nil {
            margin.connection.clear()
            margins[key] = nil
            layOut(key)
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

    func setNoteHeight(_ height: CGFloat, for note: MarginNoteUiModel, in chapter: ReadChapterKey) {
        set(height, in: \.noteHeights, for: note.noteId, chapter: chapter)
    }

    private func set<Key>(
        _ height: CGFloat,
        in heights: ReferenceWritableKeyPath<ReadNoteMarginModel, [Key: CGFloat]>,
        for key: Key,
        chapter: ReadChapterKey?
    ) {
        guard self[keyPath: heights][key] != height else { return }
        self[keyPath: heights][key] = height
        if let chapter {
            layOut(chapter)
        }
    }

    /// In place of the same chapter in another Bible version, whose notes stay until this one's arrive: without them the
    /// text would move to the middle and back.
    private func follow(_ chapter: ChapterRef, as key: ReadChapterKey) {
        let previous = margins[key]
        previous?.connection.clear()
        let connection = ViewModelConnection { try NativeViewModels.shared.createNoteMargin(chapter: chapter) }
        margins[key] = ChapterMargin(chapter: chapter, connection: connection, notes: previous?.notes ?? [])
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in
                    self?.margins[key]?.notes = state.marginNotes
                    self?.layOut(key)
                },
            ]
        }
    }

    /// Writes only what changed, since every row on screen reads this.
    private func layOut(_ chapter: ReadChapterKey) {
        let notes = margins[chapter]?.notes ?? []
        let chapterRows = rows[chapter] ?? []
        let layout = ReadNoteMarginLayout(
            rows: notes.isEmpty ? [] : chapterRows,
            notes: notes,
            rowHeights: rowHeights,
            headingHeights: headingHeights,
            noteHeights: noteHeights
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

    private struct ChapterMargin {
        let chapter: ChapterRef
        let connection: ViewModelConnection<NoteMarginViewModel>
        var notes: [MarginNoteUiModel]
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
#endif
