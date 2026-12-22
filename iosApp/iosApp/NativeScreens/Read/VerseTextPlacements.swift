import Shared
import SwiftUI

/// Where a verse's words are in the reader's text, kept by its row. Not observable: only a touch reads it, so nothing
/// is drawn again as it changes.
final class VerseTextPlacement {
    /// The words' frame in `VerseTextPlacements.space`.
    var frame: CGRect = .zero
    var layout: Text.Layout? {
        didSet { cachedWords = nil }
    }

    var text = "" {
        didSet { cachedWords = nil }
    }

    /// Read from the layout at the first touch after it changes, not at every point a drag reports.
    private var cachedWords: VerseTextLayout?

    private var words: VerseTextLayout? {
        if cachedWords == nil, let layout {
            cachedWords = VerseTextLayout(layout, text: text)
        }
        return cachedWords
    }

    var isMeasured: Bool {
        layout != nil && !frame.isEmpty
    }

    /// Whether `point` is on a line's words, or no farther than `reach` from the first or the last.
    func isOnWords(_ point: CGPoint, reach: CGFloat) -> Bool {
        words?.isOnWords(point.relative(to: frame.origin), reach: reach) ?? false
    }

    func offset(closestTo point: CGPoint) -> Int? {
        words?.offset(closestTo: point.relative(to: frame.origin))
    }

    func caret(at offset: Int, isEnd: Bool) -> CGRect? {
        words?
            .caret(at: offset, isEnd: isEnd)?
            .offsetBy(dx: frame.minX, dy: frame.minY)
    }
}

/// The verses on screen and where their words are, so that a finger dragging a phrase, which leaves the verse it
/// started on, finds the words under it.
final class VerseTextPlacements {
    /// The coordinates of the whole text, which don't move as it scrolls.
    static let space: NamedCoordinateSpace = .named("readerText")
    /// The gap between two verses counts as text of the closer one, so a touch there isn't lost.
    static let verticalReach: CGFloat = 6
    /// How far beside a line's words a Pencil's stroke may start.
    private static let strokeReach: CGFloat = 16

    private struct Key: Hashable {
        let chapter: ReadChapterKey
        let verseNumber: Int32
    }

    /// The stroke of an Apple Pencil over these verses.
    let pencilStroke = PencilStroke()

    /// Only the chapter's reference: a row keeps its entry while the chapter's model is replaced at every change.
    private var placements: [Key: (chapter: ChapterRef, placement: VerseTextPlacement)] = [:]

    func add(_ placement: VerseTextPlacement, chapter: ReadChapterUiModel, verseNumber: Int32) {
        placements[Key(chapter: ReadChapterKey(chapter), verseNumber: verseNumber)] = (chapter.chapter, placement)
    }

    /// A row that comes back may show before the older one leaves, so only the row that is still there is removed.
    func remove(_ placement: VerseTextPlacement, chapter: ReadChapterUiModel, verseNumber: Int32) {
        let key = Key(chapter: ReadChapterKey(chapter), verseNumber: verseNumber)
        if placements[key]?.placement === placement {
            placements[key] = nil
        }
    }

    /// The words under `point`, or nothing over a verse's number, a heading or anything else of the text.
    func words(at point: CGPoint) -> (chapter: ChapterRef, position: VersePosition)? {
        words(at: point) { $0.frame.insetBy(dx: 0, dy: -Self.verticalReach).contains(point) }
    }

    /// The words a Pencil that goes down at `point` starts its stroke on. Unlike a finger's touch, not the blank after a
    /// short line.
    func strokeStart(at point: CGPoint) -> (chapter: ChapterRef, position: VersePosition)? {
        words(at: point) {
            $0.frame.insetBy(dx: -Self.strokeReach, dy: -Self.verticalReach).contains(point)
                && $0.isOnWords(point, reach: Self.strokeReach)
        }
    }

    private func words(
        at point: CGPoint,
        in isTouched: (VerseTextPlacement) -> Bool
    ) -> (chapter: ChapterRef, position: VersePosition)? {
        let touched = placements.first { isTouched($0.value.placement) }
        guard let touched, let offset = touched.value.placement.offset(closestTo: point) else { return nil }
        return (
            touched.value.chapter,
            VersePosition(verseNumber: touched.key.verseNumber, offset: Int32(offset))
        )
    }

    /// The place in `chapter`'s words closest to `point`, wherever it is, so a drag never stalls between two verses.
    func position(in chapter: ReadChapterKey, closestTo point: CGPoint) -> VersePosition? {
        let closest = placements
            // Why: a row just added is still at zero, so it would be the closest to a finger above the first verse.
            .filter { $0.key.chapter == chapter && $0.value.placement.isMeasured }
            .min { $0.value.placement.frame.verticalDistance(to: point) < $1.value.placement.frame.verticalDistance(to: point) }
        guard let closest, let offset = closest.value.placement.offset(closestTo: point) else { return nil }
        return VersePosition(verseNumber: closest.key.verseNumber, offset: Int32(offset))
    }

    func caret(in chapter: ReadChapterKey, at position: VersePosition, isEnd: Bool) -> CGRect? {
        placements[Key(chapter: chapter, verseNumber: position.verseNumber)]?.placement
            .caret(at: Int(position.offset), isEnd: isEnd)
    }
}

extension CGPoint {
    func relative(to origin: CGPoint) -> CGPoint {
        CGPoint(x: x - origin.x, y: y - origin.y)
    }

    func distance(to other: CGPoint) -> CGFloat {
        hypot(x - other.x, y - other.y)
    }
}

private extension CGRect {
    func verticalDistance(to point: CGPoint) -> CGFloat {
        max(minY - point.y, point.y - maxY, 0)
    }
}
