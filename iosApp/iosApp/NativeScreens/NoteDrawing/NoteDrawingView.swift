import Shared
import SwiftUI

/// What was written by hand in a note, read-only: as wide as its box, as tall as the writing. It draws the shared
/// strokes itself, with no PencilKit, so it is the same on every Apple platform.
struct NoteDrawingView: View {
    enum Fit {
        /// Keeps the canvas's width, so the writing has the size its writer gave it.
        case canvas
        /// Fills the box with the writing, for a small preview.
        case content
    }

    /// Of a marker's color, on a canvas too.
    static let markerOpacity = 0.4

    let drawing: NoteDrawing
    let strings: VerseNoteText
    var fit: Fit = .canvas
    /// Shared by the views that draw the same drawing; without one, the view keeps its own.
    var shapes: NoteDrawingShapeCache?

    @Environment(\.colorScheme) private var colorScheme
    @State private var ownShapes = NoteDrawingShapeCache()

    var body: some View {
        let shape = (shapes ?? ownShapes).shape(for: drawing)
        let viewBox = shape.viewBox(fit)
        Canvas { context, size in
            let scale = size.width / viewBox.width
            context.scaleBy(x: scale, y: scale)
            context.translateBy(x: -viewBox.minX, y: -viewBox.minY)
            for stroke in shape.strokes {
                draw(stroke, in: context)
            }
        }
        .aspectRatio(viewBox.width / viewBox.height, contentMode: .fit)
        .accessibilityElement()
        .accessibilityLabel(strings.text("handwritten"))
        .accessibilityAddTraits(.isImage)
    }

    /// The ink with no color of its own. Opaque, unlike the text's: where two pieces of a line meet, a see-through one
    /// would show a darker dot.
    private var themeInk: Color {
        colorScheme == .dark ? .white : .black
    }

    private func draw(_ stroke: NoteDrawingShape.Stroke, in context: GraphicsContext) {
        guard stroke.isMarker else {
            draw(stroke.pieces, color: stroke.color, in: context)
            return
        }
        // See-through as a whole, or the marker's own overlaps would show.
        var marker = context
        marker.opacity = Self.markerOpacity
        marker.drawLayer { layer in
            draw(stroke.pieces, color: stroke.color, in: layer)
        }
    }

    private func draw(_ pieces: [NoteDrawingShape.Piece], color: Color?, in context: GraphicsContext) {
        for piece in pieces {
            context.stroke(
                piece.path,
                with: .color(color ?? themeInk),
                style: StrokeStyle(lineWidth: piece.width, lineCap: .round, lineJoin: .round)
            )
        }
    }
}

/// Keeps the drawing's paths while the drawing stays the same: reading every point from the shared code is slow.
final class NoteDrawingShapeCache {
    private var drawing: NoteDrawing?
    private var shape: NoteDrawingShape?

    func shape(for drawing: NoteDrawing) -> NoteDrawingShape {
        if let shape, self.drawing === drawing { return shape }
        let shape = NoteDrawingShape(drawing)
        self.drawing = drawing
        self.shape = shape
        return shape
    }
}

/// A note's drawing where there is no room to say more: the drawing, or that there is one while it is on its way or
/// when a newer app wrote it. Nothing in a note with none.
struct NoteDrawingPreview: View {
    let drawing: NoteDrawing?
    let status: NoteDrawingStatus
    let strings: VerseNoteText
    var fit: NoteDrawingView.Fit = .canvas
    var shapes: NoteDrawingShapeCache?

    var body: some View {
        if let drawing {
            NoteDrawingView(drawing: drawing, strings: strings, fit: fit, shapes: shapes)
        } else if status != .none {
            Label(strings.text("handwritten"), systemImage: "pencil.line")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }
}
