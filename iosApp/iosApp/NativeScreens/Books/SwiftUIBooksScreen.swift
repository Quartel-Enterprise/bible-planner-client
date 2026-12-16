import Observation
import Shared
import SwiftUI

/// Keeps the books ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class BooksScreenModel {
    private(set) var state: (any BooksUiState)? = nil
    /// Goes up by one on each `ScrollToTop` action, so the view scrolls its list back to the first row.
    private(set) var scrollToTopRequest = 0

    @ObservationIgnored private var voiceRecognizer: VoiceSearchRecognizer?

    @ObservationIgnored private let connection = ViewModelConnection<BooksViewModel> {
        try NativeViewModels.shared.createBooks()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: BooksUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// Ends the screen: stops watching and clears the ViewModel, which cancels its work.
    func clear() {
        MainActor.assumeIsolated { voiceRecognizer?.stop() }
        connection.clear()
    }

    private func handle(_ action: BooksUiAction) {
        switch action {
        case is BooksUiActionScrollToTop:
            scrollToTopRequest += 1
        case let start as BooksUiActionStartVoiceRecognition:
            // The watchers deliver on the main thread, where the recognizer lives.
            MainActor.assumeIsolated {
                let recognizer = voiceRecognizer ?? VoiceSearchRecognizer()
                voiceRecognizer = recognizer
                recognizer.start(
                    languageTag: start.languageTag,
                    microphoneId: start.microphoneId
                ) { [weak self] report in
                    self?.send(report.booksEvent)
                }
            }
        case is BooksUiActionStopVoiceRecognition:
            MainActor.assumeIsolated { voiceRecognizer?.stop() }
        case is BooksUiActionOpenMicrophoneSettings:
            MainActor.assumeIsolated { VoiceSearchRecognizer.openMicrophoneSettings() }
        default:
            break
        }
    }
}

/// Builds the SwiftUI books list inside the shared Books tab; Compose disposes it when the tab goes away for good.
enum BooksScreens {
    static func books() -> any NativeScreen {
        let model = BooksScreenModel()
        return SwiftUITabScreen(rootView: BooksView(model: model), usesLargeTitle: false, onDispose: model.clear)
    }
}
