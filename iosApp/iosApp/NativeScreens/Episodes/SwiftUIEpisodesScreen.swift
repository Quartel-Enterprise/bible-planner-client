import Observation
import Shared
import SwiftUI

/// Keeps the Episodes ViewModel for the tab's lifetime and follows its state and actions.
@Observable
final class EpisodesScreenModel {
    private(set) var state: (any EpisodesUiState)? = nil

    @ObservationIgnored private let connection = ViewModelConnection<EpisodesViewModel> {
        try NativeViewModels.shared.createEpisodes()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in
                    if action is EpisodesUiActionShowPlaybackFailure {
                        EpisodesNotice.showPlaybackFailure()
                    }
                },
            ]
        }
    }

    func send(_ event: any EpisodesUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// Ends the tab: stops watching and clears the ViewModel, which cancels its work.
    func clear() {
        connection.clear()
    }
}

/// The notices every episodes surface shows on the root's snackbar, as Android does.
enum EpisodesNotice {
    static func showPlaybackFailure() {
        let strings = EpisodesText(localization: NativeLocalization.current())
        NativeSnackbar.shared.show(text: strings.text("playback_failed"), isDismissible: true)
    }

    /// Within this long of the last one, a download failure is the same one again.
    private static let sameFailureWindow: TimeInterval = 2
    /// The player and the series under it both hear a download fail; only the first one tells the person.
    nonisolated(unsafe) private static var lastDownloadFailure: Date?

    /// An alert instead while the downloads sheet is open, since the root's snackbar would sit under it.
    static func showDownloadFailure(isNoStorage: Bool) {
        let now = Date()
        if let last = lastDownloadFailure, now.timeIntervalSince(last) < sameFailureWindow { return }
        lastDownloadFailure = now
        let strings = EpisodesText(localization: NativeLocalization.current())
        NativeMessage.show(
            strings.downloadFailure(isNoStorage: isNoStorage),
            isDismissible: true,
            buttonTitle: strings.text("ok"),
            besides: nil
        )
    }
}

/// Builds the SwiftUI Episodes tab; the root disposes it when the tab goes away for good.
enum EpisodesScreens {
    static func episodes() -> any NativeScreen {
        let model = EpisodesScreenModel()
        return SwiftUITabScreen(rootView: EpisodesView(model: model), usesLargeTitle: false, onDispose: model.clear)
    }

    static func series(route: EpisodeSeriesNavRoute) -> any NativeScreen {
        SwiftUIEpisodeSeriesScreen(route: route)
    }

    static func player(route: EpisodePlayerNavRoute) -> any NativeScreen {
        SwiftUIEpisodePlayerScreen(route: route)
    }
}
