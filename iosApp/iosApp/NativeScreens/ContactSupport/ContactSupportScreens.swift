import Shared

/// Builds the SwiftUI contact support screen with its screen model.
enum ContactSupportScreens {
    static func contactSupport() -> any NativeScreen {
        let model = ContactSupportScreenModel()
        return SwiftUIWideDialogScreen(
            rootView: { isDialog in ContactSupportView(model: model, isDialog: isDialog) },
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel, model.dismiss),
            onDispose: model.clear
        )
    }
}
