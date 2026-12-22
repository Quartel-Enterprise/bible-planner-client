import Observation
import Shared
import SwiftUI

/// A snackbar of the shared screen, shown as an alert.
enum DayAlert: Equatable {
    case message(DayMessageKind)
    case text(String)
}

/// Keeps the day's ViewModel for the screen's lifetime, follows its state and actions, and owns the notes text.
@Observable
final class DayScreenModel {
    private(set) var state: (any DayUiState)? = nil
    /// What the notes field shows; see `syncNotes`.
    private(set) var notes = ""
    /// Bumped by `DayUiAction.ClearFocus`, so the notes field gives up its focus.
    private(set) var focusClearCount = 0
    var alert: DayAlert? = nil
    /// The day study card.
    let studyCard = DayStudyCardModel()

    @ObservationIgnored private let connection: ViewModelConnection<DayViewModel>
    /// Notes sent to the ViewModel, so a state that arrives late never overwrites newer keystrokes.
    @ObservationIgnored private var noteEchoes = PendingEchoes()

    init(route: DayNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createDay(route: route) }
        studyCard.onDayEvent = { [weak self] event in
            self?.send(event)
        }
        connection.watch { viewModel in
            [
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
            ]
        }
    }

    func send(_ event: DayUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func editNotes(_ text: String) {
        guard text != notes else { return }
        notes = text
        noteEchoes.append(text)
        send(DayUiEventOnNotesChanged(notes: text))
    }

    /// Ends the screen: stops watching and clears the ViewModel, which saves notes still waiting for their debounce.
    func clear() {
        studyCard.clear()
        connection.clear()
    }

    private func receive(_ state: any DayUiState) {
        self.state = state
        if let loaded = state as? DayUiStateLoaded {
            syncNotes(loaded.day.notes ?? "")
            studyCard.start(passages: loaded.day.passages, route: loaded.dayRoute)
        }
    }

    /// The field keeps what the user types: notes the ViewModel echoes back are skipped, and any other value (deleted
    /// from the dialog, or removed by the free notes limit) replaces the field's text.
    private func syncNotes(_ stateNotes: String) {
        if let replacement = noteEchoes.replacement(for: stateNotes, fieldText: notes) {
            notes = replacement
        }
    }

    private func handle(_ action: any DayUiAction) {
        if let snackBar = action as? DayUiActionShowSnackBar {
            alert = .message(DayMessageKind(snackBar.message))
        } else if let snackBar = action as? DayUiActionShowSnackBarText {
            alert = .text(snackBar.message)
        } else if action is DayUiActionClearFocus {
            focusClearCount += 1
        }
    }
}

/// Builds the SwiftUI day in place of the shared Day entry.
enum DayScreens {
    static func day(route: DayNavRoute) -> any NativeScreen {
        let model = DayScreenModel(route: route)
        return SwiftUIWideDialogScreen(
            rootView: { isDialog in DayView(model: model, isDialog: isDialog) },
            onUserDismiss: { model.send(DayUiEventOnBackClick.shared) },
            onDispose: model.clear
        )
    }
}
