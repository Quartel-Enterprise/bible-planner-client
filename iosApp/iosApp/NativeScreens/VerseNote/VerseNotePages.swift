#if os(iOS)
import Shared
import SwiftUI

/// The verse note sheet's two sides on an iPhone and an iPad, typed text and handwriting, under the passage and the
/// switch between them. Both are one note, saved together.
struct VerseNotePages<TypedPage: View>: View {
    private static var quoteLineLimit: Int { 2 }

    let state: VerseNoteUiState
    let canvas: () -> NoteCanvasModel
    let reference: String
    let strings: VerseNoteText
    let onEvent: (VerseNoteUiEvent) -> Void
    @ViewBuilder let typedPage: () -> TypedPage

    @Environment(\.verticalSizeClass) private var verticalSizeClass
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(NativePresentation.self) private var presentation: NativePresentation?
    @State private var fold = ReaderFold()

    private var isHandwriting: Bool { state.inputMode == .handwriting }

    /// The writing takes the lower half of a half open iPhone Duo, the one that lies flat, and leaves the text on the
    /// upper one. Typing needs that half for the keyboard.
    /// Held on its side, the fold runs between left and right and there is no lower half.
    private var restsBelowFold: Bool {
        isHandwriting && fold.isHalfOpen && fold.windowSize.height > fold.windowSize.width
    }

    /// The passage steps aside where it would take the room of what is being written.
    private var isQuoteShown: Bool {
        !state.quote.isEmpty && verticalSizeClass != .compact && !restsBelowFold && !dynamicTypeSize.isAccessibilitySize
    }

    var body: some View {
        VStack(spacing: 12) {
            header
            if isHandwriting {
                VerseNoteHandwritingEditor(state: state, canvas: canvas(), strings: strings, onEvent: onEvent)
            } else {
                typedPage()
            }
        }
        .background(Color(uiColor: isHandwriting ? .systemBackground : .systemGroupedBackground))
        .readsReaderFold($fold)
        .onChange(of: restsBelowFold, initial: true) { _, restsBelowFold in
            presentation?.restsBelowFold = restsBelowFold
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text(reference)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                if isQuoteShown {
                    Text(state.quote)
                        .font(.system(.subheadline, design: .serif).italic())
                        .lineLimit(Self.quoteLineLimit)
                        .textSelection(.enabled)
                }
            }
            Picker(strings.text("mode_label"), selection: mode) {
                Text(strings.text("text_label")).tag(VerseNoteInputMode.text)
                Text(strings.text("mode_handwriting")).tag(VerseNoteInputMode.handwriting)
            }
            .pickerStyle(.segmented)
            .labelsHidden()
            if state.isDrawingTooLarge {
                Label(strings.text("drawing_too_large"), systemImage: "exclamationmark.triangle.fill")
                    .font(.footnote)
                    .foregroundStyle(.red)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.top, 4)
        .onChange(of: state.isDrawingTooLarge) { _, isTooLarge in
            if isTooLarge {
                AccessibilityNotification.Announcement(strings.text("drawing_too_large")).post()
            }
        }
    }

    private var mode: Binding<VerseNoteInputMode> {
        Binding(
            get: { state.inputMode },
            set: { inputMode in
                guard inputMode != state.inputMode else { return }
                onEvent(VerseNoteUiEventOnInputModeClick(inputMode: inputMode))
            }
        )
    }
}
#endif
