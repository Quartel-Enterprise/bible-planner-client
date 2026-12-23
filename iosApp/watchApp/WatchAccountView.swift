import SwiftUI
import WatchShared

/// Every screen of the watch belongs to an account, so without one the app is the connect flow and nothing else.
struct WatchAccountView: View {
    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createConnect() },
            onAction: { (_: KotlinUnit) in }
        ) { uiState, presenter in
            if uiState is WatchConnectUiStateSignedIn {
                WatchHomeView()
            } else {
                WatchConnectScreen(uiState: uiState, onEvent: presenter.onEvent)
            }
        }
    }
}
