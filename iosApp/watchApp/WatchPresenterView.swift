import Observation
import SwiftUI
import WatchShared

/// Draws a screen over one of the shared presenters, which lives while the screen is on the stack, covered or not.
///
/// Koin only fails to build one on a wiring bug; the screen then stays on its loading state instead of crashing.
struct WatchPresenterView<Presenter: AnyObject, UiState: AnyObject, UiAction: AnyObject, Content: View>: View {
    let createHolder: () throws -> WatchPresenterHolder<Presenter, UiState, UiAction>
    let onAction: (UiAction) -> Void
    @ViewBuilder let content: (UiState, Presenter) -> Content

    @State private var model: WatchPresenterModel<Presenter, UiState, UiAction>?

    var body: some View {
        ZStack {
            if let presenter = model?.presenter, let uiState = model?.uiState {
                content(uiState, presenter)
            } else {
                ProgressView()
            }
        }
        .onAppear {
            guard model == nil else { return }
            model = WatchPresenterModel(createHolder: createHolder, onAction: onAction)
        }
    }
}

@Observable
private final class WatchPresenterModel<Presenter: AnyObject, UiState: AnyObject, UiAction: AnyObject> {
    private(set) var uiState: UiState?

    @ObservationIgnored private let holder: WatchPresenterHolder<Presenter, UiState, UiAction>?

    var presenter: Presenter? {
        holder?.presenter
    }

    init(
        createHolder: () throws -> WatchPresenterHolder<Presenter, UiState, UiAction>,
        onAction: @escaping (UiAction) -> Void
    ) {
        holder = try? createHolder()
        _ = holder?.stateWatcher.observe { [weak self] uiState in self?.uiState = uiState }
        _ = holder?.actionWatcher.observe(onEach: onAction)
    }

    deinit {
        holder?.clear()
    }
}
