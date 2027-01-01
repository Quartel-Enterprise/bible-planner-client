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
    /// Where a stage last was in the window, as it reports it.
    @ObservationIgnored var reportedStageFrame: CGRect? {
        didSet { onStageFrameChange?() }
    }
    /// Whether the page's layout has a stage to report one.
    /// Why: a flag rather than clearing the frame, since a stage on its way out still reports during a rotation.
    @ObservationIgnored var hasStageSlot = true {
        didSet { onStageFrameChange?() }
    }
    /// Where the stage is, which the page's minimize flies from and Picture-in-Picture's layer lies on.
    var stageFrame: CGRect? {
        hasStageSlot ? reportedStageFrame : nil
    }
    @ObservationIgnored var onStageFrameChange: (() -> Void)?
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
