import SwiftUI
import WatchShared

/// The connect flow. Its first screens are the stack's root, and the ones a person can go back from are pushed over it.
struct WatchConnectScreen: View {
    private enum Step {
        case connecting
    }

    let uiState: any WatchConnectUiState
    let onEvent: (any WatchConnectUiEvent) -> Void

    @Environment(\.scenePhase) private var scenePhase
    @State private var isTracked = false

    var body: some View {
        NavigationStack(path: path) {
            // A swipe back shows the root for a moment, and the pushed step drawn there too would look like a second copy.
            ZStack {
                if isFirstScreen {
                    WatchConnectView(uiState: uiState, onEvent: onEvent)
                } else {
                    Color.clear
                }
            }
            .navigationDestination(for: Step.self) { _ in
                WatchConnectView(uiState: uiState, onEvent: onEvent)
            }
        }
        .onChange(of: isVisible, initial: true) { _, isVisible in
            guard isVisible, !isTracked else { return }
            isTracked = true
            try? WatchScreens.shared.trackScreen(screen: .connect)
        }
    }

    /// The system empties the path when the person goes back.
    private var path: Binding<[Step]> {
        Binding(
            get: { isFirstScreen ? [] : [.connecting] },
            set: { steps in
                if steps.isEmpty, !isFirstScreen { onEvent(WatchConnectUiEventOnBack.shared) }
            }
        )
    }

    private var isFirstScreen: Bool {
        switch uiState {
        case is WatchConnectUiStateLoading, is WatchConnectUiStateWelcome, is WatchConnectUiStateSessionEnded,
             is WatchConnectUiStateDownloadingPlan: true
        default: false
        }
    }

    /// Not in the background: the system also starts the app there, to sync, with nobody looking.
    private var isVisible: Bool {
        scenePhase != .background && !(uiState is WatchConnectUiStateLoading)
    }
}

private struct WatchConnectView: View {
    let uiState: any WatchConnectUiState
    let onEvent: (any WatchConnectUiEvent) -> Void

    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        switch uiState {
        case let state as WatchConnectUiStateWelcome: welcome(testAccounts: state.testAccounts)
        case let state as WatchConnectUiStateSessionEnded:
            message(
                symbol: "person",
                title: "session_ended_title",
                note: "session_ended_note",
                button: "connect_again",
                event: WatchConnectUiEventOnConnectClick.shared,
                testAccounts: state.testAccounts
            )
        case is WatchConnectUiStateConnecting: progress(title: "connecting")
        case is WatchConnectUiStateGettingCode: progress(title: "getting_code")
        case is WatchConnectUiStateDownloadingPlan: downloadingPlan
        // watchOS can't open the iPhone's sign-in, so the person signs in there and tries again here.
        case is WatchConnectUiStatePhoneSignedOut:
            retry(symbol: "person", title: "iphone_signed_out_title", note: "iphone_signed_out_note")
        case is WatchConnectUiStatePhoneOutOfReach:
            retry(symbol: "iphone.slash", title: "iphone_far", note: WatchIphoneReach.note, offersCode: true)
        case is WatchConnectUiStatePhoneAppMissing:
            retry(symbol: "iphone", title: "iphone_app_missing", offersCode: true)
        // The iPhone would refuse the same account again, and a code can be typed on a device with another one.
        case is WatchConnectUiStateAccountWithoutEmail:
            message(
                symbol: "person",
                title: "no_email_title",
                note: "no_email_note",
                button: "use_code",
                event: WatchConnectUiEventOnUseCodeClick.shared
            )
        case is WatchConnectUiStateNoConnection:
            retry(symbol: "wifi.slash", title: "no_connection_title", note: "no_connection_note")
        case is WatchConnectUiStateFailed:
            retry(symbol: "exclamationmark.circle", title: "connect_failed_title", note: "connect_failed_note", offersCode: true)
        case let state as WatchConnectUiStateCode: code(state)
        case is WatchConnectUiStateCodeExpired:
            message(
                symbol: "timer",
                title: "code_expired_title",
                note: "code_expired_note",
                button: "new_code",
                event: WatchConnectUiEventOnUseCodeClick.shared
            )
        default: ProgressView()
        }
    }

    private func welcome(testAccounts: [TestAccount]) -> some View {
        WatchButtonPage(
            buttonText: WatchText.text("connect"),
            emphasis: .primary,
            onButtonClick: { onEvent(WatchConnectUiEventOnConnectClick.shared) }
        ) {
            Image("AppLogo")
                .resizable()
                .frame(width: 30, height: 30)
                .clipShape(.circle)
                .padding(.bottom, 6)
                .accessibilityHidden(true)
            Text(WatchText.text("connect_account"))
                .font(.title3.bold())
            Text(WatchText.text("connect_note"))
                .font(.footnote)
                .foregroundStyle(.secondary)
            testAccountButtons(testAccounts)
        }
    }

    /// Only a Debug build with the developers' secret lists accounts here (docs/getting-started.md).
    @ViewBuilder
    private func testAccountButtons(_ accounts: [TestAccount]) -> some View {
        ForEach(accounts, id: \.self) { account in
            WatchSmallButton(text: WatchText.text(account == .pro ? "test_account_pro" : "test_account_free")) {
                onEvent(WatchConnectUiEventOnTestAccountClick(account: account))
            }
            .fixedSize()
            .padding(.top, 8)
        }
    }

    private func progress(title: String) -> some View {
        WatchCenteredPage {
            ProgressView()
                .fixedSize()
                .padding(.bottom, 8)
            Text(WatchText.text(title))
                .font(.headline)
        }
    }

    private var downloadingPlan: some View {
        WatchCenteredPage {
            Image(systemName: "checkmark")
                .font(.title2.bold())
                .foregroundStyle(contrast == .increased ? .black : .white)
                .frame(width: 52, height: 52)
                .background(.tint, in: .circle)
                .padding(.bottom, 8)
                .accessibilityHidden(true)
            Text(WatchText.text("connected"))
                .font(.headline)
            Text(WatchText.text("downloading_plan"))
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private func code(_ state: WatchConnectUiStateCode) -> some View {
        WatchTextPage {
            WatchKicker(text: WatchText.text("code_kicker"))
            Text(state.code)
                .font(.largeTitle.bold().monospacedDigit())
                .lineLimit(1)
                .minimumScaleFactor(0.5)
                .speechSpellsOutCharacters()
            Text(WatchText.text("code_valid_minutes", Int(state.validMinutes)))
                .font(.footnote)
                .foregroundStyle(.secondary)
            Text(WatchText.text("code_note"))
                .font(.footnote)
                .padding(.top, 10)
        }
    }

    private func retry(symbol: String, title: String, note: String? = nil, offersCode: Bool = false) -> some View {
        message(
            symbol: symbol,
            title: title,
            note: note,
            button: "try_again",
            event: WatchConnectUiEventOnRetryClick.shared,
            offersCode: offersCode
        )
    }

    private func message(
        symbol: String,
        title: String,
        note: String?,
        button: String,
        event: any WatchConnectUiEvent,
        offersCode: Bool = false,
        testAccounts: [TestAccount] = []
    ) -> some View {
        WatchMessagePage(
            symbol: symbol,
            title: WatchText.text(title),
            note: note.map { WatchText.text($0) },
            buttonText: WatchText.text(button),
            onButtonClick: { onEvent(event) }
        ) {
            if offersCode {
                WatchSmallButton(text: WatchText.text("use_code")) { onEvent(WatchConnectUiEventOnUseCodeClick.shared) }
                    .fixedSize()
                    .padding(.top, 8)
            }
            testAccountButtons(testAccounts)
        }
    }
}
