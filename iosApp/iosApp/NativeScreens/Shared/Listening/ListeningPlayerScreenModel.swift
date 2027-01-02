import Observation
import Shared

/// Keeps the listening player's ViewModel for the lifetime of the sheet, or of the pane beside the reader, and follows
/// its state.
@Observable
final class ListeningPlayerScreenModel {
    private(set) var state: ChapterListeningPlayerUiState?
    /// The last chapter that played, so the sheet keeps its content while it slides away after listening stops.
    private(set) var player: ListeningPlayerUiModel?

    @ObservationIgnored private var holder: ViewModelHolder<ChapterListeningPlayerViewModel>?
    @ObservationIgnored private var watches: [any Watch] = []

    /// `isEmbedded` is the player in the pane beside the reader, whose ViewModel never navigates; the sheet's closes
    /// its route when listening stops.
    init(isEmbedded: Bool = false) {
        // Koin only fails here on a wiring bug; the sheet then stays on its loading state instead of crashing.
        let viewModels = NativeViewModels.shared
        guard let holder = try? (isEmbedded ? viewModels.createEmbeddedListeningPlayer() : viewModels.createListeningPlayer())
        else { return }
        self.holder = holder
        // The player's ViewModel has no UiAction: it closes itself through the shared back stack.
        watches = [
            holder.viewModel.stateWatcher.observe { [weak self] state in
                self?.state = state
                if let player = state.player {
                    self?.player = player
                }
            },
        ]
    }

    func send(_ event: any ChapterListeningPlayerUiEvent) {
        holder?.viewModel.onEvent(event: event)
    }

    func clear() {
        watches.forEach { $0.cancel() }
        watches = []
        holder?.clear()
        holder = nil
    }
}
