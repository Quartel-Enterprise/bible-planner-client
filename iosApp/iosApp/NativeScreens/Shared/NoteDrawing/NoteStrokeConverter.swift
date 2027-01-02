import PencilKit
import Shared
import SwiftUI

/// Turns the shared strokes of a handwritten note into PencilKit's and back (see
/// `docs/architecture/note-drawing-format.md`).
///
/// Close, not exact: PencilKit rounds what it keeps. So a canvas sends back the shared stroke each of its strokes came
/// from, and converts only what was drawn since (`NoteStrokeLedger`).
enum NoteStrokeConverter {
    /// The marker's color, the one Android draws with too.
    static let markerColor: any HighlightColor = HighlightColorPreset(preset: PresetHighlightColor.yellow)

    /// Why black and not the label color: PencilKit keeps a color as it looks in the light theme and turns black into
    /// white by itself in the dark one. A dynamic color would be frozen in the theme of the moment, then turned.
    private static let themeInk = PlatformColor.black
    private static let averageForce = 1.0
    /// Between the points of a piece of a cut stroke, in canvas units: close enough that the line stays smooth, and
    /// not so close that a note grows as it is erased. A wide line hides a longer step.
    private static let shortestPieceStep = 4.0
    private static let pieceStepPerWidth = 0.5
    private static let uprightAltitude = Double.pi / 2

    static func ink(tool: NoteStrokeTool, color: (any HighlightColor)?) -> PKInk {
        if tool == .marker {
            let marker = color.map { PlatformColor(ReadHighlight.swatch($0)) } ?? themeInk
            return PKInk(.marker, color: marker.withAlphaComponent(NoteDrawingView.markerOpacity))
        }
        return PKInk(.pen, color: color.map { PlatformColor(ReadHighlight.swatch($0)) } ?? themeInk)
    }

    /// `seed` and `creationDate` tell the stroke apart once PencilKit hands it back.
    static func pencilStroke(from stroke: NoteStroke, seed: UInt32, creationDate: Date) -> PKStroke {
        // Points sampled on the line serve as control points: a few points apart, the curve they give stays on them.
        let points = stroke.strokePoints.map { point in
            let width = point.tipWidth?.doubleValue ?? stroke.lineWidth
            return PKStrokePoint(
                location: CGPoint(x: point.positionX, y: point.positionY),
                timeOffset: TimeInterval(point.timeOffsetMillis) / 1000,
                size: CGSize(width: width, height: point.tipHeight?.doubleValue ?? width),
                opacity: point.tipOpacity?.doubleValue ?? 1,
                force: point.touchForce?.doubleValue ?? averageForce,
                azimuth: point.penAzimuth?.doubleValue ?? 0,
                altitude: point.penAltitude?.doubleValue ?? uprightAltitude
            )
        }
        return PKStroke(
            ink: ink(tool: stroke.strokeTool, color: stroke.inkColor),
            path: PKStrokePath(controlPoints: points, creationDate: creationDate),
            randomSeed: seed
        )
    }

    /// What is left of a stroke: the whole of it, or the pieces between the cuts of an eraser that takes only what it
    /// touches, since the shared format has no field for a cut. `source` is the shared stroke a cut one came from,
    /// whose color and width its pieces keep.
    static func noteStrokes(from stroke: PKStroke, lineWidth: Double, source: NoteStroke? = nil) -> [NoteStroke] {
        guard stroke.mask != nil else {
            return [
                noteStroke(
                    from: stroke,
                    points: Array(stroke.path),
                    curveKind: .splineControlPoints,
                    lineWidth: lineWidth,
                    source: source
                ),
            ]
        }
        let step = max(shortestPieceStep, (source?.lineWidth ?? lineWidth) * pieceStepPerWidth)
        return stroke.maskedPathRanges.map { range in
            // The steps stop short of the cut, so its edge is added.
            let points = Array(stroke.path.interpolatedPoints(in: range, by: .distance(step)))
                + [stroke.path.interpolatedPoint(at: range.upperBound)]
            return noteStroke(
                from: stroke,
                points: points,
                curveKind: .samples,
                lineWidth: lineWidth,
                source: source
            )
        }
    }

    /// The color comes from the tool, or from the stroke it came from, not from the ink: PencilKit gives back a color
    /// it has already resolved.
    private static func noteStroke(
        from stroke: PKStroke,
        points: [PKStrokePoint],
        curveKind: NoteStrokeCurveKind,
        lineWidth: Double,
        source: NoteStroke?
    ) -> NoteStroke {
        let isMarker = stroke.ink.inkType == .marker
        return NoteStroke(
            strokeTool: isMarker ? .marker : .pen,
            inkColor: source.map(\.inkColor) ?? (isMarker ? markerColor : nil),
            lineWidth: source?.lineWidth ?? lineWidth,
            curveKind: curveKind,
            strokePoints: points.map { point in
                let location = point.location.applying(stroke.transform)
                return NoteStrokePoint(
                    positionX: location.x,
                    positionY: location.y,
                    timeOffsetMillis: Int64((point.timeOffset * 1000).rounded()),
                    tipWidth: KotlinDouble(value: point.size.width),
                    tipHeight: KotlinDouble(value: point.size.height),
                    tipOpacity: KotlinDouble(value: point.opacity),
                    touchForce: KotlinDouble(value: point.force),
                    penAzimuth: KotlinDouble(value: point.azimuth),
                    penAltitude: KotlinDouble(value: point.altitude)
                )
            }
        )
    }
}

/// Remembers the shared stroke behind each stroke on a canvas, so a stroke nobody touched is sent back as it came and
/// a drawing doesn't wear down as it goes from one device to another.
struct NoteStrokeLedger {
    /// What PencilKit keeps of a stroke through an edit, an undo and a redo.
    struct Key: Hashable {
        let seed: UInt32
        let creationDate: Date
        /// The parts an eraser left, nil for a whole stroke: a cut stroke is no longer the one it came from.
        let remainingRanges: [ClosedRange<CGFloat>]?

        init(_ stroke: PKStroke) {
            seed = stroke.randomSeed
            creationDate = stroke.path.creationDate
            remainingRanges = stroke.mask == nil ? nil : stroke.maskedPathRanges
        }

        private init(seed: UInt32, creationDate: Date) {
            self.seed = seed
            self.creationDate = creationDate
            remainingRanges = nil
        }

        /// The stroke before any eraser cut it.
        var whole: Key { Key(seed: seed, creationDate: creationDate) }
    }

    private var noteStrokes: [Key: [NoteStroke]] = [:]
    private var nextSeed: UInt32 = 0

    /// The shared strokes as PencilKit's, remembered in place of the ones before: a new drawing leaves nothing to undo
    /// back to them.
    mutating func pencilDrawing(from strokes: [NoteStroke]) -> PKDrawing {
        noteStrokes = [:]
        return PKDrawing(strokes: strokes.map { stroke in
            nextSeed += 1
            let pencilStroke = NoteStrokeConverter.pencilStroke(
                from: stroke,
                seed: nextSeed,
                creationDate: Date(timeIntervalSinceReferenceDate: TimeInterval(nextSeed))
            )
            noteStrokes[Key(pencilStroke)] = [stroke]
            return pencilStroke
        })
    }

    /// The canvas' strokes as the shared ones. `lineWidth` is the width of the tool that drew the new ones; what an
    /// eraser left of a known stroke keeps that stroke's color and width.
    mutating func noteStrokes(from drawing: PKDrawing, lineWidth: (PKInk) -> Double) -> [NoteStroke] {
        drawing.strokes.flatMap { stroke in
            let key = Key(stroke)
            if let known = noteStrokes[key] { return known }
            let whole = key.remainingRanges == nil ? nil : noteStrokes[key.whole]
            let converted = NoteStrokeConverter.noteStrokes(
                from: stroke,
                lineWidth: lineWidth(stroke.ink),
                source: whole?.count == 1 ? whole?.first : nil
            )
            noteStrokes[key] = converted
            return converted
        }
    }
}
