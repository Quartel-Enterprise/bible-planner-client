import Observation
import Shared
import SwiftUI

/// Kotlin enums reach Swift as classes, so this mirrors one by `name` to get exhaustive switches.
enum ConnectWatchStatusKind: String {
    case typing = "TYPING"
    case sending = "SENDING"
    case connected = "CONNECTED"
    case invalidCode = "INVALID_CODE"
    case tooManyAttempts = "TOO_MANY_ATTEMPTS"
    case accountWithoutEmail = "ACCOUNT_WITHOUT_EMAIL"
    case failed = "FAILED"
    case offline = "OFFLINE"

    init?(_ status: ConnectWatchStatus) {
        self.init(rawValue: status.name)
    }
}

/// Maps the connect watch sheet to text in the in-app language.
struct ConnectWatchText: Equatable, LocalizedStringTable {
    static let table = "ConnectWatch"

    let localization: NativeLocalization

    /// What went wrong, under the cells; nil while nothing did.
    func problem(_ status: ConnectWatchStatusKind) -> String? {
        switch status {
        case .typing, .sending, .connected: nil
        case .invalidCode: text("invalid_code")
        case .tooManyAttempts: text("too_many_attempts")
        case .accountWithoutEmail: text("account_without_email")
        case .failed: text("failed")
        case .offline: text("offline")
        }
    }
}

/// Keeps the connect watch ViewModel for the sheet's lifetime and follows its state and actions.
@Observable
final class ConnectWatchScreenModel {
    private(set) var state: ConnectWatchUiState? = nil
    /// What the field holds. Here and not in the view, which a Mac sheet that comes back rebuilds.
    var code = ""
    /// The sheet's own controller, which a message sent as it closes doesn't count as covering the root. Read then, as
    /// the Mac makes a new one when the pane beside the profile becomes a sheet.
    @ObservationIgnored var screenController: () -> PlatformViewController? = { nil }

    @ObservationIgnored private let connection = ViewModelConnection<ConnectWatchViewModel> {
        try NativeViewModels.shared.createConnectWatch()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: ConnectWatchUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// Cleans what was typed or pasted before the ViewModel answers, so the cells never show a letter it drops. While
    /// a code is on its way the cells keep it, as the ViewModel does.
    func codeChanged(from previousCode: String) {
        if let state, state.isBusy {
            code = state.code
            return
        }
        let cleaned = WatchCodeKt.toWatchCode(code, previousCode: previousCode)
        if cleaned != code {
            code = cleaned
        }
        send(ConnectWatchUiEventOnCodeChange(text: cleaned))
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    private func receive(_ newState: ConnectWatchUiState) {
        let oldStatus = state?.status
        state = newState
        // What was typed between the tap on Connect and this state's arrival never reached the ViewModel, which was
        // already sending, so the cells go back to the code on its way.
        if newState.isBusy, code != newState.code {
            code = newState.code
        }
        guard newState.status != oldStatus, let status = ConnectWatchStatusKind(newState.status) else { return }
        // VoiceOver stays on the button or the field, so it reads the text that shows between them.
        if let problem = ConnectWatchText(localization: .current()).problem(status) {
            AccessibilityNotification.Announcement(problem).post()
        }
    }

    /// The sheet closes as the watch is connected, so the message shows on the root's snackbar.
    private func handle(_ action: any ConnectWatchUiAction) {
        guard let connected = action as? ConnectWatchUiActionNotifyConnected else { return }
        let strings = ConnectWatchText(localization: .current())
        NativeMessage.show(
            strings.format("connected", connected.deviceName),
            isDismissible: false,
            buttonTitle: strings.text("ok"),
            besides: screenController()
        )
    }
}

/// The connect watch sheet: the code the watch shows, typed in six cells, and the button that sends it.
struct ConnectWatchView: View {
    @Bindable var model: ConnectWatchScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ConnectWatchText(localization: localization)
        SheetNavigation(
            title: strings.text("title"),
            closeTitle: strings.text("close"),
            onClose: { model.send(ConnectWatchUiEventOnDismiss.shared) }
        ) {
            SheetScrollLayout {
                if let state = model.state, let status = ConnectWatchStatusKind(state.status) {
                    ConnectWatchForm(
                        code: $model.code,
                        isBusy: state.isBusy,
                        isConnectEnabled: state.isConnectEnabled,
                        status: status,
                        strings: strings,
                        onCodeChange: model.codeChanged,
                        onConnect: { model.send(ConnectWatchUiEventOnConnectClick.shared) }
                    )
                } else {
                    ProgressView()
                }
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct ConnectWatchForm: View {
    @Binding var code: String
    let isBusy: Bool
    let isConnectEnabled: Bool
    let status: ConnectWatchStatusKind
    let strings: ConnectWatchText
    let onCodeChange: (String) -> Void
    let onConnect: () -> Void

    var body: some View {
        let problem = strings.problem(status)
        let isError = problem != nil && status != .offline
        Text(strings.text("description"))
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .multilineTextAlignment(.center)
        VStack(spacing: 12) {
            WatchCodeField(
                code: $code,
                label: strings.text("code_label"),
                problem: problem,
                isError: isError,
                isLocked: isBusy,
                onCodeChange: onCodeChange,
                onSubmit: onConnect
            )
            if let problem {
                Text(problem)
                    .font(.subheadline)
                    .foregroundStyle(isError ? Color.red : Color.secondary)
                    .multilineTextAlignment(.center)
            }
        }
        Button(action: onConnect) {
            if isBusy {
                ProgressView()
                    .frame(maxWidth: .infinity)
                    .accessibilityLabel(strings.text("connecting"))
            } else {
                WideButtonLabel(title: strings.text("connect"))
            }
        }
        .sheetMainButtonStyle()
        .disabled(!isConnectEnabled)
    }
}

/// One text field over six drawn cells, not six fields: a pasted code fills them all, delete walks back through them
/// and VoiceOver hears one code instead of six unnamed letters. The field's own text and caret are clear, and the cell
/// the next character goes in has the tint's border.
private struct WatchCodeField: View {
    private let cellCornerRadius: CGFloat = 12
    /// Wider than the clear code itself.
    private let hiddenTextInset: CGFloat = 110

    @Binding var code: String
    let label: String
    let problem: String?
    let isError: Bool
    let isLocked: Bool
    let onCodeChange: (String) -> Void
    let onSubmit: () -> Void
    @FocusState private var isFocused: Bool

    var body: some View {
        let characters = Array(code)
        HStack(spacing: 8) {
            ForEach(0 ..< Int(ConnectWatchUiState.companion.CODE_LENGTH), id: \.self) { index in
                cell(
                    character: index < characters.count ? String(characters[index]) : "",
                    isCurrent: isFocused && index == characters.count
                )
            }
        }
        // The field over the cells is one line tall, so a tap on the rest of a cell reaches it through here.
        .contentShape(Rectangle())
        .onTapGesture {
            if !isLocked { isFocused = true }
        }
        .accessibilityHidden(true)
        .overlay {
            TextField(label, text: $code)
                .textFieldStyle(.plain)
                .labelsHidden()
                .font(.system(size: 16))
                .foregroundStyle(.clear)
                .tint(.clear)
                .autocorrectionDisabled()
                #if os(iOS)
                .textInputAutocapitalization(.characters)
                .keyboardType(.asciiCapable)
                #endif
                .submitLabel(.done)
                .onSubmit {
                    onSubmit()
                    #if os(iOS)
                    // Done closes the keyboard, which a refused code needs right back.
                    // After the submit, which only then takes the focus away.
                    if code.count == Int(ConnectWatchUiState.companion.CODE_LENGTH) {
                        DispatchQueue.main.async { isFocused = true }
                    }
                    #endif
                }
                #if os(macOS)
                // Beside the profile the close button takes Return (`SheetNavigation`), so the field answers it first.
                // Both sending the code is fine: the ViewModel ignores a second one.
                .onKeyPress(.return) {
                    onSubmit()
                    return .handled
                }
                #endif
                .focused($isFocused)
                // The clear code sits before the first cell, so a tap on any of them lands after it: the caret can't
                // be seen, and one left in the middle of the code would edit the wrong letter.
                .padding(.leading, -hiddenTextInset)
                .accessibilityLabel(label)
                // VoiceOver reads the problem with the field, where the person is typing.
                .accessibilityHint(problem ?? "")
                // Not disabled: that would close the keyboard, which a refused code needs right back.
                .allowsHitTesting(!isLocked)
        }
        .overlay(alignment: .leading) {
            // Takes the taps of the clear code's strip, which would put the caret in the middle of it.
            Color.clear
                .frame(width: hiddenTextInset)
                .contentShape(Rectangle())
                .onTapGesture {
                    if !isLocked { isFocused = true }
                }
                .offset(x: -hiddenTextInset)
                .accessibilityHidden(true)
        }
        .environment(\.layoutDirection, .leftToRight)
        .onChange(of: code) { previousCode, _ in onCodeChange(previousCode) }
        .onAppear { isFocused = true }
        #if os(macOS)
        .onChange(of: isFocused) {
            guard isFocused else { return }
            // AppKit selects the whole text of a field focused from code. The selection can't be seen here, so the next
            // letter would replace the code.
            DispatchQueue.main.async {
                (NSApp.keyWindow?.firstResponder as? NSTextView)?.moveToEndOfDocument(nil)
            }
        }
        #endif
    }

    private func cell(character: String, isCurrent: Bool) -> some View {
        Text(character)
            .font(.title2.weight(.semibold))
            .monospacedDigit()
            .minimumScaleFactor(0.5)
            .lineLimit(1)
            .frame(maxWidth: 46, minHeight: 56)
            .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: cellCornerRadius))
            .overlay {
                if isError || isCurrent {
                    RoundedRectangle(cornerRadius: cellCornerRadius)
                        .strokeBorder(isError ? Color.red : Color.accentColor, lineWidth: 1.5)
                }
            }
    }
}

/// Builds the connect watch sheet with its own screen model.
enum ConnectWatchScreens {
    static func connectWatch() -> any NativeSheetScreen {
        let model = ConnectWatchScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: ConnectWatchView(model: model),
            style: .fullHeightSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(ConnectWatchUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
        model.screenController = { [weak screen] in screen?.viewController }
        screen.profilePaneKind = .connectWatch
        return screen
    }
}
