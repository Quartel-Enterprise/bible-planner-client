import Observation
import Shared
import SwiftUI

/// Keeps a series' ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class EpisodeSeriesScreenModel {
    private(set) var state: (any EpisodeSeriesUiState)? = nil
    /// Whether the root shows the series beside the Episodes list, where it closes instead of going back.
    var isBesideList = false

    @ObservationIgnored private let connection: ViewModelConnection<EpisodeSeriesViewModel>

    init(route: EpisodeSeriesNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createEpisodeSeries(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in
                    switch action {
                    case is EpisodeSeriesUiActionShowPlaybackFailure:
                        EpisodesNotice.showPlaybackFailure()
                    case let failure as EpisodeSeriesUiActionShowDownloadFailure:
                        EpisodesNotice.showDownloadFailure(isNoStorage: failure.isNoStorage)
                    default:
                        break
                    }
                },
            ]
        }
    }

    func send(_ event: any EpisodeSeriesUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// Back on a page, and the close button beside the list, which only takes the series away.
    func leave() {
        send(isBesideList ? EpisodeSeriesUiEventOnCloseClick.shared : EpisodeSeriesUiEventOnBackClick.shared)
    }

    func clear() {
        connection.clear()
    }
}

/// Hosts the SwiftUI series as a page, or beside the Episodes list on a wide window.
final class SwiftUIEpisodeSeriesScreen: NativeScreen, BesideListScreen {
    let viewController: PlatformViewController
    let listItemId: String
    private let model: EpisodeSeriesScreenModel

    init(route: EpisodeSeriesNavRoute) {
        listItemId = route.bookId
        let model = EpisodeSeriesScreenModel(route: route)
        self.model = model
        viewController = makePageController(rootView: EpisodeSeriesView(model: model))
    }

    /// Beside the list the window's title and toolbar stay the list's, as for a book beside the Books list.
    func setBesideList(_ isBeside: Bool) {
        guard model.isBesideList != isBeside else { return }
        model.isBesideList = isBeside
    }

    func dispose() {
        model.clear()
    }
}
