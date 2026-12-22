#if os(iOS)
import Shared
import SwiftUI

/// The margin's cells over the rows of the text, which are a lazy list: a canvas in one of its rows would leave the
/// screen with that row, while what is written on it still runs beside the next ones.
struct ReadNoteMarginLayer: View {
    /// The coordinate space of the rows and of this layer.
    static let space = "note_margin"

    let margin: ReadNoteMarginModel
    let columns: ReadNoteMarginColumns
    let strings: VerseNoteText

    var body: some View {
        ZStack(alignment: .topLeading) {
            // Takes the text's height, whatever the cells'.
            Color.clear
                .allowsHitTesting(false)
            ForEach(margin.places) { place in
                ReadNoteMarginCellView(margin: margin, place: place, strings: strings)
                    .frame(width: columns.noteWidth, height: place.height, alignment: .top)
                    .offset(y: place.top)
                    .onDisappear { margin.leaveCanvas(of: place) }
            }
        }
        .frame(width: columns.noteWidth)
    }
}

/// A verse's place in the margin: what its note says, and under it the canvas. A drawing a newer app wrote, or that
/// hasn't arrived, is named instead: writing over it would erase what nobody here has seen.
private struct ReadNoteMarginCellView: View {
    let margin: ReadNoteMarginModel
    let place: ReadNoteMarginModel.Place
    let strings: VerseNoteText

    @ScaledMetric(relativeTo: .caption2) private var labelHeight: CGFloat = 20

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let note, isHeadShown {
                ReadMarginNote(
                    note: note,
                    shapes: margin.drawingShapes(of: note),
                    strings: strings,
                    isDrawingShown: !note.isDrawingEditable,
                    onTap: open
                )
                    .fixedSize(horizontal: false, vertical: true)
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
                        margin.setNoteHeight(height, for: place.cell, in: place.chapter)
                    }
            }
            if note?.isDrawingEditable ?? true {
                writing
            }
        }
        .onChange(of: isHeadShown, initial: true) { _, isShown in
            if !isShown { margin.setNoteHeight(0, for: place.cell, in: place.chapter) }
        }
    }

    private var note: MarginNoteUiModel? {
        place.cell.note
    }

    /// Only what is not handwriting stands over the canvas: a note that starts being written on would otherwise push
    /// down what is under the Pencil.
    private var isHeadShown: Bool {
        note.map { $0.hasTypedText || !$0.isDrawingEditable } ?? false
    }

    private var writing: some View {
        NoteMarginCanvas(
            model: { margin.canvas(for: place) },
            liveCanvases: margin.liveCanvases,
            roomAboveInk: isHeadShown ? 4 : labelHeight
        )
            .background(alignment: .topLeading) {
                if !isHeadShown {
                    Text(verses)
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(note == nil ? .tertiary : .secondary)
                }
            }
            .overlay(alignment: .bottomLeading) {
                if note?.isDrawingTooLarge == true {
                    Text(strings.text("drawing_too_large"))
                        .font(.caption2)
                        .foregroundStyle(.red)
                        .padding(4)
                        .background(.background.opacity(0.9), in: .rect(cornerRadius: 6))
                        .allowsHitTesting(false)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("\(strings.text("handwritten")), \(verses)")
            .accessibilityHint(strings.text("edit_title"))
            .accessibilityAddTraits(.isButton)
            .accessibilityAction(.default, open)
            // Only the Pencil writes here, so an empty place has nothing to offer to VoiceOver.
            .accessibilityHidden(note?.noteDrawing == nil)
    }

    private var verses: String {
        note.map(strings.marginVerses) ?? strings.format("margin_verses", String(place.cell.verseNumber))
    }

    private func open() {
        guard let note else { return }
        margin.endWriting()
        margin.open(note, in: place.chapter)
    }
}

/// Keeps `fold` on where the fold of an open iPhone Duo crosses the view this is behind, nil where none does.
struct ReadFoldReader: UIViewRepresentable {
    @Binding var fold: CGRect?

    func makeUIView(context _: Context) -> FoldView {
        FoldView()
    }

    func updateUIView(_ view: FoldView, context _: Context) {
        view.onChange = { fold = $0 }
    }

    final class FoldView: UIView {
        var onChange: ((CGRect?) -> Void)?
        private var reported: CGRect?

        init() {
            super.init(frame: .zero)
            isUserInteractionEnabled = false
        }

        @available(*, unavailable)
        required init?(coder: NSCoder) {
            fatalError("init(coder:) is not supported")
        }

        override func layoutSubviews() {
            super.layoutSubviews()
            let fold = verticalFoldFrame
            guard fold != reported else { return }
            reported = fold
            // After the layout pass, since changing SwiftUI state during it is not allowed.
            DispatchQueue.main.async { [weak self] in self?.onChange?(fold) }
        }
    }
}
#endif
