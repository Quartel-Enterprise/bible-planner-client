import Observation
import Shared
import SwiftUI

/// Keeps the book details ViewModel for the screen's lifetime and follows its state.
@Observable
final class BookDetailsScreenModel {
    private(set) var state: (any BookDetailsUiState)? = nil
    /// Whether the root shows the book beside the Books list, where it closes instead of going back.
    var isBesideList = false
    /// The book's series card, with a ViewModel of its own.
    let episodes: BookEpisodesSectionModel

    @ObservationIgnored private let connection: ViewModelConnection<BookDetailsViewModel>

    init(route: BookDetailsNavRoute) {
        episodes = BookEpisodesSectionModel(route: route)
        connection = ViewModelConnection { try NativeViewModels.shared.createBookDetails(route: route) }
        // The ViewModel has no UiAction: it navigates through the shared back stack itself.
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: any BookDetailsUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        episodes.clear()
        connection.clear()
    }
}

/// Hosts the SwiftUI book details in place of the shared entry; Compose disposes it when the entry leaves the back
/// stack.
final class SwiftUIBookDetailsScreen: NativeScreen, BesideListScreen {
    let viewController: PlatformViewController
    let listItemId: String
    private let model: BookDetailsScreenModel

    init(route: BookDetailsNavRoute) {
        listItemId = route.bookId
        let model = BookDetailsScreenModel(route: route)
        self.model = model
        viewController = makePageController(rootView: BookDetailsView(model: model))
    }

    /// Beside the list the window's title and toolbar stay the list's: on the Mac the root keeps the book's `pageBar`
    /// out (`NativeRootPageController.setCovered`) rather than turning its bridging off, which crashes while it is in
    /// the window.
    func setBesideList(_ isBeside: Bool) {
        guard model.isBesideList != isBeside else { return }
        model.isBesideList = isBeside
    }

    func dispose() {
        model.clear()
    }
}
