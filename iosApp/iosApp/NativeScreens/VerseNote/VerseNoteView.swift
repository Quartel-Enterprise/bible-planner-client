import Observation
import Shared
import SwiftUI

/// Keeps the verse note ViewModel for the sheet's lifetime, follows its state, and owns the note's text.
@Observable
final class VerseNoteScreenModel {
    private(set) var state: VerseNoteUiState? = nil
    /// What the editor shows: the saved note until the user types, then only what they type.
    private(set) var text = ""

    @ObservationIgnored private let connection: ViewModelConnection<VerseNoteViewModel>
    @ObservationIgnored private var isTextEdited = false

    init(route: VerseNoteNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createVerseNote(route: route) }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) }]
        }
    }

    /// Typed text that isn't blank, as the shared Save button asks. The Mac shows the note's drawing, so there a note
    /// with one can be saved with no text.
    var canSave: Bool {
        #if os(macOS)
        state?.isSaveEnabled == true
        #else
        !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        #endif
    }

    func edit(_ newText: String) {
        guard newText != text else { return }
        isTextEdited = true
        text = newText
        send(VerseNoteUiEventOnTextChange(text: newText))
    }

    func send(_ event: VerseNoteUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    /// The saved note arrives once it loads; after the user typed, the ViewModel keeps their text and so does this.
    private func receive(_ state: VerseNoteUiState) {
        self.state = state
        if !isTextEdited {
            text = state.text
        }
    }
}

/// The verse note sheet: the passage and its text, the editor, and the buttons to save or delete the note.
struct VerseNoteView: View {
    private let quoteLineLimit = 3
    private let editorMinHeight: CGFloat = 160

    let model: VerseNoteScreenModel
    /// Read once: the app language can't change while the sheet covers the app.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]
    @FocusState private var isEditorFocused: Bool
    /// The confirmation the user already answered, so it doesn't come back before the ViewModel closes it.
    @State private var isDeleteAnswered = false

    var body: some View {
        let strings = VerseNoteText(localization: localization)
        let placeholder = strings.text("placeholder")
        NavigationStack {
            Form {
                if let state = model.state {
                    passageSection(state: state)
                    #if os(macOS)
                    if state.drawingStatus != .none {
                        VerseNoteHandwritingSection(state: state, strings: strings, onEvent: model.send)
                    }
                    #endif
                }
                Section {
                    TextField(
                        placeholder,
                        text: Binding(get: { model.text }, set: model.edit),
                        prompt: Text(placeholder),
                        axis: .vertical
                    )
                    // A Mac form draws the title as a label beside the field.
                    .labelsHidden()
                    .lineLimit(6...)
                    .frame(minHeight: editorMinHeight, alignment: .top)
                    .focused($isEditorFocused)
                } header: {
                    if isDrawingShown {
                        Text(strings.text("text_label"))
                    }
                }
                if model.state?.isExisting == true {
                    Section {
                        Button(role: .destructive) {
                            model.send(VerseNoteUiEventOnDeleteClick.shared)
                        } label: {
                            Label(strings.text("delete"), systemImage: "trash")
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .contentShape(Rectangle())
                        }
                        .destructiveRowButtonStyle()
                    }
                }
            }
            .sheetNavigationTitle(strings.text(model.state?.isExisting == true ? "edit_title" : "title"))
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.text("delete_cancel")) {
                        model.send(VerseNoteUiEventOnDismiss.shared)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("save")) {
                        model.send(VerseNoteUiEventOnSaveClick.shared)
                    }
                    .disabled(!model.canSave)
                }
            }
        }
        .alert(deleteTitle(strings), isPresented: deleteBinding) {
            Button(strings.text("delete_confirm"), role: .destructive) {
                isDeleteAnswered = true
                model.send(VerseNoteUiEventOnDeleteConfirm.shared)
            }
            Button(strings.text("delete_cancel"), role: .cancel) {
                isDeleteAnswered = true
                model.send(VerseNoteUiEventOnDeleteCancel.shared)
            }
        } message: {
            Text(strings.text("delete_body"))
        }
        .onChange(of: model.state?.isDeleteConfirmationVisible == true) { _, isVisible in
            if !isVisible { isDeleteAnswered = false }
        }
        // A note with a drawing opens at the drawing: the focus would scroll a tall one away to reach the text.
        .onAppear { isEditorFocused = !isDrawingShown }
        .onChange(of: isDrawingShown) { _, isShown in
            if isShown { isEditorFocused = false }
        }
        .environment(\.locale, localization.locale)
        .task {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            // On a failure the reference shows without its book instead of the sheet failing.
            do {
                bookNames = try await NativeBookNames.shared.load()
            } catch {
                dlog("Failed to load the book names: \(error)", tag: "VERSE_NOTE")
            }
        }
    }

    /// The text needs its own name only under the drawing, which the iPhone and iPad sheet doesn't show.
    private var isDrawingShown: Bool {
        #if os(macOS)
        model.state.map { $0.drawingStatus != .none } ?? false
        #else
        false
        #endif
    }

    private func passageSection(state: VerseNoteUiState) -> some View {
        Section {
            if !state.quote.isEmpty {
                Text(state.quote)
                    .font(.system(.subheadline, design: .serif).italic())
                    .lineLimit(quoteLineLimit)
                    .textSelection(.enabled)
            }
        } header: {
            Text(passageTitle(state))
                .textCase(nil)
        }
    }

    /// The passage's reference, saying so when the note is about a phrase of it.
    private func passageTitle(_ state: VerseNoteUiState) -> String {
        let reference = reference(state)
        guard state.isPhraseQuote else { return reference }
        return VerseNoteText(localization: localization).format("phrase_reference", reference)
    }

    private func reference(_ state: VerseNoteUiState) -> String {
        AnnotationsText.reference(
            bookName: bookNames[state.bookId.name] ?? "",
            chapterNumber: state.chapterNumber,
            verseNumbers: state.verseNumbers
        )
    }

    private func deleteTitle(_ strings: VerseNoteText) -> String {
        guard let state = model.state else { return "" }
        return strings.format("delete_title", reference(state))
    }

    /// The alert's buttons send their own events; this only keeps it closed until the ViewModel catches up.
    private var deleteBinding: Binding<Bool> {
        Binding(
            get: { model.state?.isDeleteConfirmationVisible == true && !isDeleteAnswered },
            set: { isShowing in
                if !isShowing { isDeleteAnswered = true }
            }
        )
    }
}

/// Maps the verse note sheet's state to text in the in-app language.
struct VerseNoteText: Equatable, LocalizedStringTable {
    static let table = "VerseNote"

    let localization: NativeLocalization
}
