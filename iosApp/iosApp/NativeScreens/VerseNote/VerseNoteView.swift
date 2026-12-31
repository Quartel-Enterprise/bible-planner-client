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
    #if os(iOS)
    /// The writing surface, made the first time the handwriting page shows; it keeps its undo while the text shows.
    @ObservationIgnored private var canvas: NoteCanvasModel?
    #endif

    init(route: VerseNoteNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createVerseNote(route: route) }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) }]
        }
    }

    /// Typed text that isn't blank, or something written by hand.
    var canSave: Bool {
        state?.isSaveEnabled == true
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
        #if os(iOS)
        canvas?.receive(state.noteDrawing)
        #endif
    }

    #if os(iOS)
    /// Brings the tool picker back after an alert took its place. The typed text has no canvas on screen to focus.
    func refocusCanvas() {
        canvas?.takeFocus()
    }

    func canvasForWriting() -> NoteCanvasModel {
        if let canvas { return canvas }
        let canvas = NoteCanvasModel()
        canvas.onDrawingChange = { [weak self] drawing in
            self?.send(VerseNoteUiEventOnDrawingChange(noteDrawing: drawing))
        }
        canvas.receive(state?.noteDrawing)
        self.canvas = canvas
        return canvas
    }
    #endif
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
    /// The sheet is on its way out, so nothing takes the focus back.
    @State private var isDeleteConfirmed = false

    var body: some View {
        let strings = VerseNoteText(localization: localization)
        NavigationStack {
            pages(strings)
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
                isDeleteConfirmed = true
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
            // Also as it opens: the system can report the last one closed after the ViewModel closed it.
            isDeleteAnswered = false
            guard !isVisible else { return }
            #if os(iOS)
            if !isDeleteConfirmed { model.refocusCanvas() }
            #endif
        }
        #if os(macOS)
        // A note with a drawing opens at the drawing: the focus would scroll a tall one away to reach the text.
        .onAppear { isEditorFocused = !isDrawingShown }
        .onChange(of: isDrawingShown) { _, isShown in
            if isShown { isEditorFocused = false }
        }
        #endif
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

    /// The note's text and handwriting: two pages under a switch on an iPhone or an iPad, one form on a Mac, which only
    /// shows the handwriting.
    @ViewBuilder
    private func pages(_ strings: VerseNoteText) -> some View {
        #if os(iOS)
        if let state = model.state {
            VerseNotePages(
                state: state,
                canvas: model.canvasForWriting,
                reference: reference(state),
                strings: strings,
                onEvent: model.send
            ) {
                // Each time it shows, since the field is then a new one, but not while the note loads: it may turn out
                // to be handwritten, and the keyboard would come up only to go away.
                form(strings)
                    .onAppear { isEditorFocused = isPageKnown(state) }
                    .onChange(of: isPageKnown(state)) { _, isKnown in
                        if isKnown { isEditorFocused = true }
                    }
            }
        } else {
            // Something for the title and the buttons to stand on until the first state.
            Color.clear
        }
        #else
        form(strings)
        #endif
    }

    private func form(_ strings: VerseNoteText) -> some View {
        let placeholder = strings.text("placeholder")
        return Form {
            #if os(macOS)
            if let state = model.state {
                passageSection(state: state)
                if state.drawingStatus != .none {
                    VerseNoteHandwritingSection(state: state, strings: strings, onEvent: model.send)
                }
            }
            #endif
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
                .multilineFieldReturn()
            } header: {
                if isDrawingShown {
                    Text(strings.text("text_label"))
                }
            } footer: {
                #if os(iOS)
                if isPencilHintShown {
                    Text(strings.text("pencil_text_hint"))
                }
                #endif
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
    }

    #if os(iOS)
    /// An iPad's text fields turn a Pencil's handwriting into typed text by themselves.
    private var isPencilHintShown: Bool { UIDevice.current.userInterfaceIdiom == .pad }

    /// Whether the note said if it has handwriting, which chooses the page it opens on.
    private func isPageKnown(_ state: VerseNoteUiState) -> Bool {
        state.isDrawingEditable || state.drawingStatus != .none
    }
    #endif

    /// The text needs its own name only under the drawing, which the iPhone and iPad sheet doesn't show.
    private var isDrawingShown: Bool {
        #if os(macOS)
        model.state.map { $0.drawingStatus != .none } ?? false
        #else
        false
        #endif
    }

    #if os(macOS)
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
    #endif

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
