import Shared
import SwiftUI

extension View {
    /// Asks before a note's handwriting is erased. `onClose` runs once the question is gone, whatever the answer.
    func clearDrawingAlert(
        state: VerseNoteUiState,
        strings: VerseNoteText,
        onEvent: @escaping (VerseNoteUiEvent) -> Void,
        onClose: @escaping () -> Void = {}
    ) -> some View {
        modifier(ClearDrawingAlert(state: state, strings: strings, onEvent: onEvent, onClose: onClose))
    }
}

private struct ClearDrawingAlert: ViewModifier {
    let state: VerseNoteUiState
    let strings: VerseNoteText
    let onEvent: (VerseNoteUiEvent) -> Void
    let onClose: () -> Void

    /// The confirmation the user already answered, so it doesn't come back before the ViewModel closes it.
    @State private var isAnswered = false

    func body(content: Content) -> some View {
        content
            .alert(strings.text("clear_drawing_title"), isPresented: isPresented) {
                Button(strings.text("clear_drawing_confirm"), role: .destructive) {
                    isAnswered = true
                    onEvent(VerseNoteUiEventOnClearDrawingConfirm.shared)
                }
                Button(strings.text("delete_cancel"), role: .cancel) {
                    isAnswered = true
                    onEvent(VerseNoteUiEventOnClearDrawingCancel.shared)
                }
            } message: {
                Text(strings.text("clear_drawing_body"))
            }
            .onChange(of: state.isClearDrawingConfirmationVisible) { _, isVisible in
                // Also as it opens: the system can report the last one closed after the ViewModel closed it.
                isAnswered = false
                if !isVisible { onClose() }
            }
    }

    /// The buttons send their own events; this only keeps the alert closed until the ViewModel catches up.
    private var isPresented: Binding<Bool> {
        Binding(
            get: { state.isClearDrawingConfirmationVisible && !isAnswered },
            set: { isShowing in
                if !isShowing { isAnswered = true }
            }
        )
    }
}
