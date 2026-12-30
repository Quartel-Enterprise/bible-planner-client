import Observation
import SwiftUI
import WatchShared

/// Draws a screen over one of the shared presenters, which lives while the screen is on the stack, covered or not.
///
/// Koin only fails to build one on a wiring bug; the screen then stays on its loading state instead of crashing.
struct WatchPresenterView<Presenter: AnyObject, UiState: AnyObject, UiAction: AnyObject, Content: View>: View {
    /// The actions wait for the screen to be visible again, as on Wear OS.
    var isVisible = true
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
            let model = WatchPresenterModel(createHolder: createHolder, onAction: onAction)
            self.model = model
            model.followState(true)
            model.followActions(isVisible)
        }
        .onChange(of: isVisible) { _, isVisible in model?.followActions(isVisible) }
    }
}

/// What a view reads from a presenter. It follows nothing until told to.
@Observable
final class WatchPresenterModel<Presenter: AnyObject, UiState: AnyObject, UiAction: AnyObject> {
    private(set) var uiState: UiState?

    @ObservationIgnored private let holder: WatchPresenterHolder<Presenter, UiState, UiAction>?
    @ObservationIgnored private let onAction: (UiAction) -> Void
    @ObservationIgnored private var stateWatch: (any Watch)?
    @ObservationIgnored private var actionWatch: (any Watch)?

    var presenter: Presenter? {
        holder?.presenter
    }

    init(
        createHolder: () throws -> WatchPresenterHolder<Presenter, UiState, UiAction>,
        onAction: @escaping (UiAction) -> Void
    ) {
        holder = try? createHolder()
        self.onAction = onAction
    }

    /// The last state stays while it isn't followed.
    func followState(_ isFollowing: Bool) {
        stateWatch?.cancel()
        stateWatch = isFollowing ? holder?.stateWatcher.observe { [weak self] uiState in self?.uiState = uiState } : nil
    }

    func followActions(_ isFollowing: Bool) {
        actionWatch?.cancel()
        actionWatch = isFollowing ? holder?.actionWatcher.observe(onEach: onAction) : nil
    }

    deinit {
        holder?.clear()
    }
}
