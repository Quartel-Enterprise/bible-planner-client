#if os(iOS)
import Shared
import SwiftUI

/// The "By hand" side of the verse note sheet: the canvas under its undo, redo and clear, since the system's tool picker
/// floats over the bottom of the screen. A drawing that hasn't arrived, or that a newer app wrote, is named instead:
/// writing over it would erase what nobody here has seen.
struct VerseNoteHandwritingEditor: View {
    private static let boxRadius: CGFloat = 16

    let state: VerseNoteUiState
    let canvas: NoteCanvasModel
    let strings: VerseNoteText
    let onEvent: (VerseNoteUiEvent) -> Void

    var body: some View {
        VStack(spacing: 12) {
            if let unavailableText {
                ContentUnavailableView(
                    strings.text("handwritten"),
                    systemImage: "pencil.line",
                    description: Text(unavailableText)
                )
                .background(boxFill, in: box)
            } else {
                actions
                writingBox
            }
        }
        .padding(.horizontal)
        .padding(.bottom, 12)
        .padding(.bottom, canvas.pickerRoom)
        .background { NotePickerRoomReader(model: canvas) }
        .ignoresSafeArea(.keyboard)
        .clearDrawingAlert(state: state, strings: strings, onEvent: onEvent, onClose: canvas.takeFocus)
    }

    private var writingBox: some View {
        NoteCanvas(
            model: canvas,
            isEditable: state.isDrawingEditable,
            label: strings.text("canvas_label"),
            hint: isHintShown ? hint : nil
        )
        .overlay {
            if isHintShown {
                Text(hint)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .padding()
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
            }
        }
        .background(boxFill)
        .clipShape(box)
        .frame(maxHeight: .infinity)
    }

    private var actions: some View {
        HStack(spacing: 20) {
            Button(strings.text("undo"), systemImage: "arrow.uturn.backward", action: canvas.undo)
                .labelStyle(.iconOnly)
                .disabled(!canvas.canUndo)
            Button(strings.text("redo"), systemImage: "arrow.uturn.forward", action: canvas.redo)
                .labelStyle(.iconOnly)
                .disabled(!canvas.canRedo)
            Spacer()
            if state.isExisting {
                Button(strings.text("delete"), systemImage: "trash", role: .destructive) {
                    onEvent(VerseNoteUiEventOnDeleteClick.shared)
                }
                .labelStyle(.iconOnly)
            }
            Button(strings.text("clear_drawing_confirm")) {
                onEvent(VerseNoteUiEventOnClearDrawingClick.shared)
            }
            .accessibilityLabel(strings.text("clear_drawing"))
            .disabled(canvas.isEmpty)
        }
        .buttonStyle(.borderless)
        // Why: at the largest text sizes "Clear" breaks inside the word and the row takes the canvas's room.
        .dynamicTypeSize(...DynamicTypeSize.accessibility2)
        .frame(minHeight: 44)
        .padding(.horizontal, 4)
    }

    private var isPad: Bool { UIDevice.current.userInterfaceIdiom == .pad }

    private var box: RoundedRectangle { RoundedRectangle(cornerRadius: Self.boxRadius) }
    private var boxFill: Color { Color(uiColor: .secondarySystemBackground) }

    /// Not while the stored note still loads, which could be about to bring a drawing.
    private var isHintShown: Bool { canvas.isEmpty && state.isDrawingEditable }

    private var hint: String {
        strings.text(isPad ? "canvas_hint_pad" : "canvas_hint_phone")
    }

    private var unavailableText: String? {
        switch state.drawingStatus {
        case .notDownloaded: strings.text("handwritten_not_downloaded")
        case .unsupported: strings.text("handwritten_unsupported")
        default: nil
        }
    }
}
#endif
