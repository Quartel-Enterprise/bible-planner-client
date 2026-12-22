#if os(macOS)
import Shared
import SwiftUI

/// What was written by hand in the note on another device. A Mac has no pen, so it shows it and offers only to erase
/// it; a drawing it can't show (still on its way, or from a newer app) stays as it is.
struct VerseNoteHandwritingSection: View {
    private static let boxPadding: CGFloat = 12

    let state: VerseNoteUiState
    let strings: VerseNoteText
    let onEvent: (VerseNoteUiEvent) -> Void

    /// The confirmation the user already answered, so it doesn't come back before the ViewModel closes it.
    @State private var isClearAnswered = false

    var body: some View {
        Section {
            if let drawing = state.noteDrawing {
                NoteDrawingView(drawing: drawing, strings: strings)
                    .padding(Self.boxPadding)
                    .frame(maxWidth: .infinity)
                Button(role: .destructive) {
                    onEvent(VerseNoteUiEventOnClearDrawingClick.shared)
                } label: {
                    Label(strings.text("clear_drawing"), systemImage: "eraser")
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .contentShape(Rectangle())
                }
                .destructiveRowButtonStyle()
            } else {
                Label(strings.text("handwritten"), systemImage: "pencil.line")
                    .foregroundStyle(.secondary)
            }
        } footer: {
            Text(hint)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .alert(strings.text("clear_drawing_title"), isPresented: clearBinding) {
            Button(strings.text("clear_drawing_confirm"), role: .destructive) {
                isClearAnswered = true
                onEvent(VerseNoteUiEventOnClearDrawingConfirm.shared)
            }
            Button(strings.text("delete_cancel"), role: .cancel) {
                isClearAnswered = true
                onEvent(VerseNoteUiEventOnClearDrawingCancel.shared)
            }
        } message: {
            Text(strings.text("clear_drawing_body"))
        }
        .onChange(of: state.isClearDrawingConfirmationVisible) { _, isVisible in
            if !isVisible { isClearAnswered = false }
        }
    }

    private var hint: String {
        switch state.drawingStatus {
        case .notDownloaded: strings.text("handwritten_not_downloaded")
        case .unsupported: strings.text("handwritten_unsupported")
        default: strings.text("handwritten_read_only_mac")
        }
    }

    private var clearBinding: Binding<Bool> {
        Binding(
            get: { state.isClearDrawingConfirmationVisible && !isClearAnswered },
            set: { isShowing in
                if !isShowing { isClearAnswered = true }
            }
        )
    }
}
#endif
