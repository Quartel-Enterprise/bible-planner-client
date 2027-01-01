import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// Keeps the episode player's ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class EpisodePlayerScreenModel {
    private(set) var state: (any EpisodePlayerUiState)? = nil

    /// Hides the page's navigation bar while the video fills an iPhone on its side.
    @ObservationIgnored var onBarHiddenChange: ((Bool) -> Void)?
    @ObservationIgnored private var isBarHidden = false
    #if os(iOS)
    /// Where the stage on screen is in the window, nil while the layout has none. The page's minimize flies from it and
    /// Picture-in-Picture's layer lies on it.
    @ObservationIgnored private(set) var stageFrame: CGRect? {
        didSet {
            if stageFrame != oldValue { onStageFrameChange?(stageFrame) }
        }
    }
    @ObservationIgnored var onStageFrameChange: ((CGRect?) -> Void)?
    /// Why: each layout draws a stage of its own, and one on its way out still reports during a rotation.
    @ObservationIgnored private var stageId: UUID?
    /// The root's handler of the stage's drags, set once the page is in the stack.
    @ObservationIgnored var onMinimizeDrag: ((EpisodeMinimizeDrag) -> Bool)?
    #endif
    @ObservationIgnored private let route: EpisodePlayerNavRoute
    @ObservationIgnored private let connection: ViewModelConnection<EpisodePlayerViewModel>

    init(route: EpisodePlayerNavRoute) {
        self.route = route
        connection = ViewModelConnection { try NativeViewModels.shared.createEpisodePlayer(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in
                    if let failure = action as? EpisodePlayerUiActionShowDownloadFailure {
                        EpisodesNotice.showDownloadFailure(isNoStorage: failure.isNoStorage)
                    }
                },
            ]
        }
    }

    func send(_ event: any EpisodePlayerUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// The close button; without a ViewModel the screen pops its own route, which nothing else would.
    func close() {
        connection.send(orLeave: route) { viewModel in
            viewModel.onEvent(event: EpisodePlayerUiEventOnCloseClick.shared)
        }
    }

    #if os(iOS)
    func stageAppeared(_ id: UUID, frame: CGRect?) {
        stageId = id
        stageFrame = frame
    }

    func stageMoved(_ id: UUID, to frame: CGRect) {
        if id == stageId { stageFrame = frame }
    }

    func stageDisappeared(_ id: UUID) {
        guard id == stageId else { return }
        stageId = nil
        stageFrame = nil
    }
    #endif

    func setBarHidden(_ isHidden: Bool) {
        guard isBarHidden != isHidden else { return }
        isBarHidden = isHidden
        onBarHiddenChange?(isHidden)
    }

    func clear() {
        connection.clear()
    }
}

/// Hosts the SwiftUI episode player as a page of the root.
final class SwiftUIEpisodePlayerScreen: NativeScreen {
    let viewController: PlatformViewController
    private let model: EpisodePlayerScreenModel

    init(route: EpisodePlayerNavRoute) {
        let model = EpisodePlayerScreenModel(route: route)
        self.model = model
        let viewController = makePageController(rootView: EpisodePlayerView(model: model))
        self.viewController = viewController
        #if os(iOS)
        model.onBarHiddenChange = { [weak viewController] isHidden in
            (viewController as? UINavigationController)?.setNavigationBarHidden(isHidden, animated: true)
        }
        #endif
    }

    func dispose() {
        model.clear()
    }
}

#if os(iOS)
extension SwiftUIEpisodePlayerScreen: EpisodeMinimizingScreen {
    var stageFrame: CGRect? {
        model.stageFrame
    }

    var landsInMiniPlayer: Bool {
        !(model.state is EpisodePlayerUiStateStopped)
    }

    var onMinimizeDrag: ((EpisodeMinimizeDrag) -> Bool)? {
        get { model.onMinimizeDrag }
        set { model.onMinimizeDrag = newValue }
    }
}
#endif
