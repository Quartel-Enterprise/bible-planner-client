import Observation
import Shared
import SwiftUI

/// Keeps the report ViewModel for the sheet's lifetime and follows its state and actions.
@Observable
final class ReportScreenModel {
    private(set) var state: ReportAiContentUiState? = nil
    /// What the field holds. Here and not in the view, which a Mac sheet that comes back rebuilds.
    var comment = ""
    /// The support address, offered to copy when no email app opened.
    var unopenedAddress: String? = nil
    let copiedNotice = CopiedNoticeModel()

    @ObservationIgnored private let route: ReportAiContentNavRoute
    @ObservationIgnored private let connection: ViewModelConnection<ReportAiContentViewModel>

    init(route: ReportAiContentNavRoute) {
        self.route = route
        connection = ViewModelConnection {
            try NativeViewModels.shared.createReportAiContent(route: route)
        }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func send(_ event: any ReportAiContentUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// The X: the ViewModel's dismissal, or, when Koin couldn't build it, the route's own pop.
    func dismiss() {
        connection.send(orLeave: route) { viewModel in
            viewModel.onEvent(event: ReportAiContentUiEventOnDismiss.shared)
        }
    }

    /// Keeps the field at the length the report takes, so nothing typed is left out of it. Text added at the end is cut
    /// to fit; any other change past the limit is undone, as Android's field does, so the end already written stays.
    func commentChanged(from oldComment: String) {
        let maxLength = Int(ReportAiContentUiState.companion.MAX_COMMENT_LENGTH)
        // Kotlin counts UTF-16 units, of which an emoji takes two or more.
        if comment.utf16.count > maxLength {
            let isAppended = comment.hasPrefix(oldComment) && oldComment.utf16.count <= maxLength
            comment = Self.prefix(isAppended ? comment : oldComment, utf16Length: maxLength)
        }
        send(ReportAiContentUiEventOnCommentChanged(text: comment))
    }

    /// The longest start of `text` within `utf16Length` UTF-16 units, cut between whole characters.
    private static func prefix(_ text: String, utf16Length: Int) -> String {
        var length = 0
        var end = text.startIndex
        for character in text {
            length += character.utf16.count
            guard length <= utf16Length else { break }
            end = text.index(after: end)
        }
        return String(text[..<end])
    }

    func clear() {
        copiedNotice.clear()
        connection.clear()
    }

    private func receive(_ newState: ReportAiContentUiState) {
        let oldFailure = ReportFailureKind(state?.failure)
        state = newState
        // What was typed between the tap on Send and this state's arrival isn't in the report on its way, so the field
        // goes back to what is.
        if newState.isSending, comment != newState.comment {
            comment = newState.comment
        }
        guard let failure = ReportFailureKind(newState.failure), failure != oldFailure else { return }
        // VoiceOver stays on the button, so it reads what shows over it.
        let message = ReportText(localization: .current()).failure(failure)
        AccessibilityNotification.Announcement(String(message.characters)).post()
    }

    private func handle(_ action: any ReportAiContentUiAction) {
        if let email = action as? ReportAiContentUiActionOpenEmail {
            guard let url = URL(string: email.mailto) else {
                unopenedAddress = email.address
                return
            }
            PlatformActions.open(url) { [weak self] in self?.unopenedAddress = email.address }
        } else if let copy = action as? ReportAiContentUiActionCopyAddress {
            PlatformActions.copy(copy.address)
            copiedNotice.show(ReportText(localization: .current()).text("address_copied"))
        }
    }
}

/// The report of a text the AI wrote: which text, what is wrong with it, a comment, and the button that sends it.
struct ReportView: View {
    @Bindable var model: ReportScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ReportText(localization: localization)
        SheetNavigation(
            title: strings.text("title"),
            closeTitle: strings.text("close"),
            isClosedByReturn: false,
            onClose: model.dismiss
        ) {
            if let state = model.state {
                ReportForm(model: model, state: state, strings: strings)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
        .alert(
            strings.text("no_email_app_title"),
            isPresented: Binding(
                get: { model.unopenedAddress != nil },
                set: { isShown in if !isShown { model.unopenedAddress = nil } }
            ),
            presenting: model.unopenedAddress
        ) { _ in
            Button(strings.text("copy")) {
                model.send(ReportAiContentUiEventOnCopyAddressClick.shared)
            }
            Button(strings.text("close"), role: .cancel) {}
        } message: { address in
            Text(strings.format("no_email_app", address))
        }
    }
}

private struct ReportForm: View {
    @Bindable var model: ReportScreenModel
    let state: ReportAiContentUiState
    let strings: ReportText

    var body: some View {
        Form {
            Section {
                VStack(alignment: .leading, spacing: 4) {
                    Text(strings.place(state))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.secondary)
                    Text(strings.format("excerpt", state.content))
                        .font(.subheadline)
                        .lineLimit(3)
                }
                .accessibilityElement(children: .combine)
            }
            Section(strings.text("reason_label")) {
                reasons
            }
            .disabled(state.isSending)
            Section {
                TextField(
                    strings.text("comment_label"),
                    text: $model.comment,
                    prompt: Text(strings.text("comment_placeholder")),
                    axis: .vertical
                )
                .labelsHidden()
                .lineLimit(2 ... 6)
                .multilineFieldReturn()
                .disabled(state.isSending)
                .onChange(of: model.comment) { oldComment, _ in model.commentChanged(from: oldComment) }
            } header: {
                Text(strings.text("comment_label"))
            } footer: {
                Text(strings.text("note"))
            }
        }
        .scrollDismissesKeyboard(.interactively)
        // Inside the footer's inset, so the notice sits above its button instead of over it.
        .copiedNotice(model.copiedNotice)
        .safeAreaInset(edge: .bottom, spacing: 0) {
            ReportFooter(state: state, strings: strings, onEvent: model.send)
        }
    }

    @ViewBuilder
    private var reasons: some View {
        #if os(macOS)
        Picker(
            strings.text("reason_label"),
            selection: Binding(
                get: { state.selectedReason },
                set: { reason in
                    if let reason { model.send(ReportAiContentUiEventOnReasonClick(reason: reason)) }
                }
            )
        ) {
            ForEach(state.reasons, id: \.name) { reason in
                Text(strings.reasonName(reason)).tag(Optional(reason))
            }
        }
        .pickerStyle(.radioGroup)
        .labelsHidden()
        #else
        ForEach(state.reasons, id: \.name) { reason in
            CheckmarkRow(title: strings.reasonName(reason), isSelected: reason == state.selectedReason) {
                model.send(ReportAiContentUiEventOnReasonClick(reason: reason))
            }
        }
        #endif
    }
}

/// What went wrong, beside the button that answers it, in sight even while the form scrolls.
private struct ReportFooter: View {
    let state: ReportAiContentUiState
    let strings: ReportText
    let onEvent: (any ReportAiContentUiEvent) -> Void

    var body: some View {
        let failure = ReportFailureKind(state.failure)
        VStack(spacing: 12) {
            if let failure {
                message(failure)
            }
            button(failure)
                .sheetMainButtonStyle()
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 12)
        .background(.bar)
    }

    private func message(_ failure: ReportFailureKind) -> some View {
        Label {
            Text(strings.failure(failure))
                .font(.subheadline)
                .frame(maxWidth: .infinity, alignment: .leading)
                .environment(\.openURL, OpenURLAction { _ in
                    onEvent(ReportAiContentUiEventOnWriteToSupportClick.shared)
                    return .handled
                })
        } icon: {
            Image(systemName: failure.systemImage)
                .foregroundStyle(.red)
        }
        .padding(12)
        .background(.red.opacity(0.12), in: RoundedRectangle(cornerRadius: 12))
    }

    @ViewBuilder
    private func button(_ failure: ReportFailureKind?) -> some View {
        switch failure {
        case .limitReached:
            Button { onEvent(ReportAiContentUiEventOnDismiss.shared) } label: {
                WideButtonLabel(title: strings.text("close"))
            }
        case .sessionEnded:
            Button { onEvent(ReportAiContentUiEventOnLoginClick.shared) } label: {
                WideButtonLabel(title: strings.text("login"))
            }
        case .noConnection, .unavailable:
            sendButton(title: strings.text("retry"))
        case nil:
            sendButton(title: strings.text(state.isSending ? "sending" : "send"))
        }
    }

    private func sendButton(title: String) -> some View {
        Button { onEvent(ReportAiContentUiEventOnSendClick.shared) } label: {
            WideButtonLabel(title: title)
        }
        .disabled(!state.canSend)
    }
}

/// Builds the report sheet with its own screen model.
enum ReportScreens {
    static func report(route: ReportAiContentNavRoute) -> any NativeSheetScreen {
        let model = ReportScreenModel(route: route)
        return SwiftUISheetScreen(
            rootView: ReportView(model: model),
            style: .fullHeightSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(ReportAiContentUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
