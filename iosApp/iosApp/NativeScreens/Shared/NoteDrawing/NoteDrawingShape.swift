import Shared
import SwiftUI

/// A note's drawing turned from the shared stroke format into paths, in the units of the canvas it was written on.
struct NoteDrawingShape {
    /// A run of a stroke drawn at one width: a path has one, while a pen's changes with the pressure.
    struct Piece {
        var path: Path
        let width: CGFloat
    }

    struct Stroke {
        let isMarker: Bool
        /// Nil for the theme's own ink.
        let color: Color?
        let pieces: [Piece]
    }

    /// How much wider or thinner, of its width, the line gets before it takes another piece: too little to see.
    private static let widthStep: CGFloat = 0.12
    /// The room left around what is written.
    private static let inset: CGFloat = 8

    let strokes: [Stroke]
    /// What the strokes cover, or the whole canvas when there are none.
    let writtenBounds: CGRect
    private let canvasWidth: CGFloat

    init(_ drawing: NoteDrawing) {
        canvasWidth = CGFloat(drawing.canvasWidth)
        var bounds = CGRect.null
        let strokes = drawing.strokes.map { stroke in
            let points = stroke.toSampledPoints().map { point in
                Point(
                    position: CGPoint(x: point.positionX, y: point.positionY),
                    width: CGFloat(point.tipWidth?.doubleValue ?? stroke.lineWidth)
                )
            }
            for point in points {
                let reach = point.width / 2 + Self.inset
                bounds = bounds.union(CGRect(origin: point.position, size: .zero).insetBy(dx: -reach, dy: -reach))
            }
            return Stroke(
                isMarker: stroke.strokeTool == .marker,
                color: stroke.inkColor.map(ReadHighlight.swatch),
                pieces: Self.pieces(points)
            )
        }
        // The marker goes under the pen whatever was drawn first, as on paper.
        self.strokes = strokes.filter(\.isMarker) + strokes.filter { !$0.isMarker }
        writtenBounds = bounds.isNull
            ? CGRect(x: 0, y: 0, width: CGFloat(drawing.canvasWidth), height: CGFloat(drawing.canvasHeight))
            : bounds
    }

    /// The part of the canvas to show, without the empty paper above and below what is written: the canvas of a note
    /// grows with the sheet it was written on.
    func viewBox(_ fit: NoteDrawingView.Fit) -> CGRect {
        switch fit {
        case .content:
            return writtenBounds
        case .canvas:
            let minX = min(0, writtenBounds.minX)
            let maxX = max(canvasWidth, writtenBounds.maxX)
            return CGRect(x: minX, y: writtenBounds.minY, width: maxX - minX, height: writtenBounds.height)
        }
    }

    private struct Point {
        let position: CGPoint
        let width: CGFloat
    }

    /// The line goes from the middle of one pair of points to the next, curving by the point between them, so where it
    /// is cut for another width both sides already run the same way and it stays smooth.
    private static func pieces(_ points: [Point]) -> [Piece] {
        guard let first = points.first else { return [] }
        guard points.count > 1 else {
            // A dot is a stroke of one point; a line of no length draws nothing.
            var dot = Path()
            dot.move(to: first.position)
            dot.addLine(to: CGPoint(x: first.position.x + 0.01, y: first.position.y))
            return [Piece(path: dot, width: first.width)]
        }
        var pieces: [Piece] = []
        var from = first.position
        for (index, point) in points.enumerated() {
            if pieces.last.map({ abs(point.width - $0.width) > $0.width * widthStep }) ?? true {
                var path = Path()
                path.move(to: from)
                pieces.append(Piece(path: path, width: point.width))
            }
            let isLast = index == points.count - 1
            let to = isLast ? point.position : middle(point.position, points[index + 1].position)
            if index == 0 || isLast {
                pieces[pieces.count - 1].path.addLine(to: to)
            } else {
                pieces[pieces.count - 1].path.addQuadCurve(to: to, control: point.position)
            }
            from = to
        }
        return pieces
    }

    private static func middle(_ first: CGPoint, _ second: CGPoint) -> CGPoint {
        CGPoint(x: (first.x + second.x) / 2, y: (first.y + second.y) / 2)
    }
}
