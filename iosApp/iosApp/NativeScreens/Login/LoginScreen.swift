import Observation
import Shared
import SwiftUI

/// Keeps the login ViewModel for the sheet's lifetime, follows its state and runs the Apple or Google sign-in it asks for.
@Observable
final class LoginScreenModel {
    private(set) var state: LoginUiState? = nil
    /// Set once "Not now" or a swipe closes the sheet, so a second one doesn't pop another route.
    private(set) var isClosing = false

    @ObservationIgnored private let notifiesResult: Bool
    /// The running sign-in. The ViewModel closes the sheet as soon as the session arrives, so the sheet can go before
    /// the result does; the ViewModel stays until then, to track the result and report it.
    @ObservationIgnored private var signInTask: Task<Void, Never>? = nil
    @ObservationIgnored private var isCleared = false
    @ObservationIgnored private let connection: ViewModelConnection<LoginViewModel>

    init(route: LoginNavRoute) {
        notifiesResult = route.notifyResultViaSnackbar
        connection = ViewModelConnection {
            try NativeViewModels.shared.createLogin(route: route)
        }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func start(_ provider: LoginProvider) {
        // The ViewModel marks the provider as loading as soon as it gets the click, so a second tap is dropped. Read
        // from the ViewModel itself: the watched copy arrives a moment later, and a quick second tap would pass it.
        let current = connection.viewModel?.state.value as? LoginUiState
        guard !isClosing, signInTask == nil, current?.loadingProvider != provider,
              current?.loadingTestAccount == nil else { return }
        // The ViewModel answers with StartNativeSignIn, which runs the system sign-in below.
        send(LoginUiEventSocialLoginClick(provider: provider))
    }

    /// A Debug build's test account (docs/getting-started.md). The ViewModel signs in itself, with no system sheet,
    /// and drops the click while another sign-in runs.
    func start(_ account: TestAccount) {
        guard !isClosing, signInTask == nil else { return }
        send(LoginUiEventTestAccountClick(account: account))
    }

    func close(with event: LoginUiEvent) {
        guard !isClosing else { return }
        isClosing = true
        send(event)
    }

    /// The text opens over the sheet, which steps aside and comes back as it was.
    func openLegalDocument(_ page: LegalPage) {
        guard !isClosing else { return }
        send(LoginUiEventLegalLinkClick(page: page))
    }

    func send(_ event: LoginUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        isCleared = true
        if signInTask == nil {
            connection.clear()
        }
    }

    /// The sheet closes as soon as the user signs in, so the success shows over whatever stays on screen, native sheets
    /// included. A failure keeps the sheet open, which already shows the error.
    private func handle(_ action: LoginUiAction) {
        if let start = action as? LoginUiActionStartNativeSignIn {
            signIn(with: start.provider)
            return
        }
        guard notifiesResult,
              let notify = action as? LoginUiActionNotifyLoginResult,
              LoginResultKind(notify.message) == .success else { return }
        let strings = LoginText(localization: .current())
        NativeNotice.show(title: strings.text("result_success"), buttonTitle: strings.text("ok"))
    }

    private func signIn(with provider: LoginProvider) {
        guard signInTask == nil else { return }
        // Holds the model strongly: the root drops the sheet once its route pops, and the result must still arrive.
        signInTask = Task { @MainActor [self] in
            let result = await SocialSignInFlow.signIn(with: provider)
            send(LoginUiEventSocialAuthResult(provider: provider, result: result))
            signInTask = nil
            if isCleared {
                connection.clear()
            }
        }
    }
}

/// Builds the login sheet and the dialogs that lead to it, each with its own ViewModel.
enum LoginScreens {
    static func login(route: LoginNavRoute) -> any NativeSheetScreen {
        let model = LoginScreenModel(route: route)
        return SwiftUISheetScreen(
            rootView: LoginView(model: model),
            style: .fittedSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.close(with: LoginUiEventDismissClick.shared)
            },
            onDispose: model.clear
        )
    }

    /// The shared UI draws it as a dialog, so it is a system alert over a clear layer here.
    static func loginWarning(route: LoginWarningNavRoute) -> any NativeSheetScreen {
        let model = LoginWarningScreenModel(route: route)
        return SwiftUISheetScreen(rootView: LoginWarningView(model: model), style: .dialog, onDispose: model.clear)
    }

    static func loginSyncNudge() -> any NativeSheetScreen {
        let model = LoginSyncNudgeScreenModel()
        return SwiftUISheetScreen(
            rootView: LoginSyncNudgeView(model: model),
            style: .sheet(detents: [.medium()]),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.close(with: LoginSyncNudgeUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
