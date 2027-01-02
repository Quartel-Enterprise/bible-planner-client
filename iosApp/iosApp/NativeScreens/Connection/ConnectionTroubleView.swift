import Observation
import Shared
import SwiftUI

enum ConnectionScreens {
    static func trouble(route: ConnectionTroubleNavRoute) -> any NativeSheetScreen {
        let model = ConnectionTroubleScreenModel(route: route)
        return SwiftUISheetScreen(
            rootView: ConnectionTroubleView(model: model),
            style: .contentSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel, model.close),
            onDispose: model.clear
        )
    }
}

/// Keeps the page's ViewModel for the sheet's lifetime.
@Observable
final class ConnectionTroubleScreenModel {
    private(set) var state: ConnectionTroubleUiState?

    @ObservationIgnored private let connection: ViewModelConnection<ConnectionTroubleViewModel>

    init(route: ConnectionTroubleNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createConnectionTrouble(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in
                    guard let fix = action as? ConnectionTroubleUiActionOpenFix, let url = fix.cause.fix?.url else { return }
                    PlatformActions.open(url)
                },
            ]
        }
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func send(_ event: ConnectionTroubleUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func close() {
        send(ConnectionTroubleUiEventOnDismiss.shared)
    }

    func clear() {
        connection.clear()
    }
}

/// What still works, what is saved and what waits while the connection fails, until everything is back.
struct ConnectionTroubleView: View {
    let model: ConnectionTroubleScreenModel
    @State private var localization = NativeLocalization.current()
    #if os(iOS)
    @Environment(NativePresentation.self) private var presentation
    #endif

    var body: some View {
        let strings = ConnectionText(localization: localization)
        container {
            VStack(spacing: 16) {
                if let state = model.state {
                    if let cause = state.cause {
                        trouble(cause: cause, state: state, strings: strings)
                    } else {
                        resolved(strings: strings)
                    }
                }
            }
            .frame(maxWidth: 480)
            .padding(24)
            .frame(maxWidth: .infinity)
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
        .onReceive(NotificationCenter.default.publisher(for: AppActivity.didBecomeActive)) { _ in
            guard let cause = model.state?.cause, cause == .wrongClock || cause.fix != nil else { return }
            model.send(ConnectionTroubleUiEventOnReturnFromFix.shared)
        }
    }

    /// The Mac sheet takes its size from this, which a scroll view doesn't report.
    private func container(@ViewBuilder content: () -> some View) -> some View {
        #if os(iOS)
        ScrollView(content: content)
            .scrollBounceBehavior(.basedOnSize)
            .onScrollGeometryChange(for: CGFloat.self) { geometry in
                (geometry.contentSize.height + geometry.contentInsets.top).rounded(.up)
            } action: { _, height in
                presentation.contentHeight = height
            }
        #else
        content().frame(width: 420)
        #endif
    }

    @ViewBuilder
    private func trouble(
        cause: ConnectionFailureCause,
        state: ConnectionTroubleUiState,
        strings: ConnectionText
    ) -> some View {
        VStack(spacing: 8) {
            ConnectionAnimationView(illustration: cause.toIllustration())
                .frame(maxWidth: 200)
            Text(strings.title(cause))
                .font(.title2.bold())
                .accessibilityAddTraits(.isHeader)
            Text(strings.message(cause))
                .foregroundStyle(.secondary)
        }
        .multilineTextAlignment(.center)
        VStack(alignment: .leading, spacing: 12) {
            fact("works", strings: strings)
            fact("saved", text: state.isSignedIn ? "saved" : "saved_signed_out", strings: strings)
            fact("waits", strings: strings)
            if cause == .unconfirmed {
                fact("tips", strings: strings)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        VStack(spacing: 8) {
            ConnectionActionButton(
                cause: cause,
                strings: strings,
                isRetrying: state.isRetrying,
                onRetry: { model.send(ConnectionTroubleUiEventOnRetryClick.shared) },
                onFix: { model.send(ConnectionTroubleUiEventOnFixClick.shared) }
            )
            if cause.fix != nil {
                ConnectionAutoRetryLabel(cause: cause, strings: strings, showsButton: true, isRetrying: state.isRetrying) {
                    model.send(ConnectionTroubleUiEventOnRetryClick.shared)
                }
            } else if let lastAttempt = state.lastAttemptAtMillis?.doubleValue {
                Text(strings.lastAttempt(Date(timeIntervalSince1970: lastAttempt / 1000)))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            Button(strings.text("close"), role: .cancel, action: model.close)
                .keyboardShortcut(.cancelAction)
        }
    }

    @ViewBuilder
    private func resolved(strings: ConnectionText) -> some View {
        Image(systemName: "checkmark.icloud")
            .font(.largeTitle)
            .foregroundStyle(.tint)
            .accessibilityHidden(true)
        Text(strings.text("resolved_title"))
            .font(.title2.bold())
            .multilineTextAlignment(.center)
            .accessibilityAddTraits(.isHeader)
        Button {
            model.close()
        } label: {
            Text(strings.text("close"))
                .frame(maxWidth: 320)
        }
        .buttonStyle(.borderedProminent)
        .controlSize(.large)
    }

    private func fact(_ key: String, text: String? = nil, strings: ConnectionText) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(strings.withDevice("\(key)_title"))
                .font(.headline)
            Text(strings.text(text ?? key))
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
        .accessibilityElement(children: .combine)
    }
}
