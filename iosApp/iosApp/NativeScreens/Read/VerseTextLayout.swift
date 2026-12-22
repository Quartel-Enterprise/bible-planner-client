import SwiftUI

/// Where each character of a verse's words stands, read from the layout SwiftUI made of them, so that a touch finds its
/// character and a phrase's handle its edge at any text size and across line breaks. Offsets are in UTF-16 units, as
/// Kotlin counts them.
struct VerseTextLayout {
    private struct Glyph {
        let offset: Int
        /// More than one for a ligature or an emoji.
        var length: Int
        let minX: CGFloat
        let maxX: CGFloat
    }

    private struct Line {
        let bounds: CGRect
        /// Where its paragraph ends, before the line break, which no glyph draws.
        let paragraphEnd: Int
        /// In reading order.
        let glyphs: [Glyph]
    }

    private let lines: [Line]

    /*
     * Why: the layout's character indices are only good to compare with each other, and they start again at each
     * paragraph, so an offset is counted from its paragraph's first character, whose place the text itself gives.
     */
    init(_ layout: Text.Layout, text: String) {
        let paragraphStarts = Self.paragraphStarts(of: text)
        var paragraph = -1
        var paragraphIndex: Text.Layout.CharacterIndex?
        var previousIndex: Text.Layout.CharacterIndex?
        var lines: [Line] = []
        for line in layout {
            let slices = line.flatMap { run in run.indices.map { run[$0 ... $0] } }
            guard let firstIndex = slices.flatMap(\.characterIndices).min() else {
                // A blank line is a paragraph with no character.
                paragraph += 1
                previousIndex = nil
                continue
            }
            if previousIndex.map({ firstIndex <= $0 }) ?? true {
                paragraph += 1
                paragraphIndex = firstIndex
            }
            previousIndex = firstIndex
            guard let paragraphIndex, paragraphStarts.indices.contains(paragraph) else { break }
            let start = paragraphStarts[paragraph]
            let glyphs = slices.compactMap { slice -> Glyph? in
                guard let index = slice.characterIndices.min() else { return nil }
                let bounds = slice.typographicBounds.rect
                return Glyph(
                    offset: start + paragraphIndex.distance(to: index),
                    length: 1,
                    minX: bounds.minX,
                    maxX: bounds.maxX
                )
            }
            let nextParagraph = paragraph + 1
            lines.append(
                Line(
                    bounds: line.typographicBounds.rect,
                    paragraphEnd: paragraphStarts.indices.contains(nextParagraph)
                        ? paragraphStarts[nextParagraph] - 1
                        : text.utf16.count,
                    glyphs: glyphs.sorted { $0.offset < $1.offset }
                )
            )
        }
        self.lines = Self.measured(lines)
    }

    /// Whether `point` is over the words of the line closest to it, or no farther than `reach` beside them.
    func isOnWords(_ point: CGPoint, reach: CGFloat) -> Bool {
        guard let line = line(closestTo: point) else { return false }
        return (line.bounds.minX - reach ... line.bounds.maxX + reach).contains(point.x)
    }

    /// The place between two characters closest to `point`, on the line closest to it.
    func offset(closestTo point: CGPoint) -> Int? {
        guard let line = line(closestTo: point), let last = line.glyphs.last else { return nil }
        guard let glyph = line.glyphs.first(where: { point.x < $0.maxX }) else { return last.offset + last.length }
        return point.x < (glyph.minX + glyph.maxX) / 2 ? glyph.offset : glyph.offset + glyph.length
    }

    /// The line a phrase's edge stands on, with no width. Where a line breaks, a phrase starts at the head of the line
    /// after it and ends at the tail of the one before.
    func caret(at offset: Int, isEnd: Bool) -> CGRect? {
        let character = isEnd ? offset - 1 : offset
        for line in lines {
            guard let glyph = line.glyphs.last(where: { $0.offset <= character }),
                  character < glyph.offset + glyph.length
            else { continue }
            let fraction = CGFloat(offset - glyph.offset) / CGFloat(glyph.length)
            let x = glyph.minX + (glyph.maxX - glyph.minX) * fraction
            return CGRect(x: x, y: line.bounds.minY, width: 0, height: line.bounds.height)
        }
        return nil
    }

    /// What the characters in `range` cover, line by line.
    func rects(of range: Range<Int>) -> [CGRect] {
        lines.compactMap { line in
            let covered = line.glyphs.filter { range.overlaps($0.offset ..< $0.offset + $0.length) }
            guard let minX = covered.map(\.minX).min(), let maxX = covered.map(\.maxX).max() else { return nil }
            return CGRect(x: minX, y: line.bounds.minY, width: maxX - minX, height: line.bounds.height)
        }
    }

    private func line(closestTo point: CGPoint) -> Line? {
        lines.min { abs($0.bounds.midY - point.y) < abs($1.bounds.midY - point.y) }
    }

    private static func paragraphStarts(of text: String) -> [Int] {
        let newline = UInt16(UInt8(ascii: "\n"))
        return [0] + text.utf16.enumerated().filter { $0.element == newline }.map { $0.offset + 1 }
    }

    /// Each glyph reaches the one after it, which counts the characters a ligature draws as one.
    private static func measured(_ lines: [Line]) -> [Line] {
        var nextOffset = Int.max
        var measured: [Line] = []
        for line in lines.reversed() {
            var glyphs = line.glyphs
            nextOffset = min(nextOffset, line.paragraphEnd)
            for index in glyphs.indices.reversed() {
                glyphs[index].length = max(1, nextOffset - glyphs[index].offset)
                nextOffset = glyphs[index].offset
            }
            measured.append(Line(bounds: line.bounds, paragraphEnd: line.paragraphEnd, glyphs: glyphs))
        }
        return measured.reversed()
    }
}
