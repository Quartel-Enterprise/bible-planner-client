import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// Builds the sheet of a book just finished, which closes through its ViewModel when swiped down.
enum BookFinaleScreens {
    static func bookFinale(route: BookFinaleNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<BookFinaleViewModel, any BookFinaleUiState, any BookFinaleUiEvent>(
            { try NativeViewModels.shared.createBookFinale(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in
            viewModel.stateWatcher.observe { state in onEach(state) }
        }
        return SwiftUISheetScreen(
            rootView: BookFinaleView(model: model),
            style: style,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(BookFinaleUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    private static var style: NativePresentationStyle {
        #if os(iOS)
        .sheet(detents: [.bookFinale, .large()])
        #else
        .fittedSheet
        #endif
    }
}

#if os(iOS)
private extension UISheetPresentationController.Detent {
    /// As tall as the cover, its lines and the button, which half of a phone would cut.
    static var bookFinale: UISheetPresentationController.Detent {
        .custom { context in
            context.containerTraitCollection.verticalSizeClass == .compact ? nil : min(context.maximumDetentValue, 500)
        }
    }
}
#endif

/// The sheet's text in the in-app language.
struct BookFinaleText: LocalizedStringTable {
    static let table = "BookFinale"

    let localization: NativeLocalization

    func title(bookName: String) -> String {
        format("title", bookName)
    }
}
