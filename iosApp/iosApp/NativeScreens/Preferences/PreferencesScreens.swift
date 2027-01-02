import Shared

/// Builds the SwiftUI theme and language screens, each with its own screen model.
enum PreferencesScreens {
    static func themeSelection() -> any NativeSheetScreen {
        let model = ThemeSelectionScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: ThemeSelectionView(model: model),
            style: .fullHeightSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(ThemeSelectionUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
        screen.profilePaneKind = .theme
        return screen
    }

    static func appLanguage() -> any NativeSheetScreen {
        let model = AppLanguageScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: AppLanguageView(model: model),
            style: .fullHeightSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(AppLanguageUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
        screen.profilePaneKind = .appLanguage
        return screen
    }
}
