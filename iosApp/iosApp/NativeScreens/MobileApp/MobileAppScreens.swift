import Shared

/// Builds the sheet to get the phone app, with the model that keeps its ViewModel.
enum MobileAppScreens {
    static func mobileApp() -> any NativeSheetScreen {
        let model = NativeScreenModel<MobileAppViewModel, Never, any MobileAppUiEvent>(
            { try NativeViewModels.shared.createMobileApp() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                guard let openLink = action as? MobileAppUiActionOpenLink, let url = URL(string: openLink.url) else {
                    return
                }
                // The watcher delivers on the main thread, where the system opens links from.
                MainActor.assumeIsolated { PlatformActions.open(url) }
            }
        }
        return SwiftUISheetScreen(
            rootView: MobileAppView(qrImage: QrCodeImageModel.mobileApp(), onEvent: model.send),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(MobileAppUiEventDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
