import Observation
import Shared
import SwiftUI

/// Keeps the contact support ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class ContactSupportScreenModel {
    private(set) var state: ContactSupportUiState? = nil
    /// Shown for a moment after each copy. Here and not in the view: the page and the dialog are two views over this
    /// model, and one that a resize brings back must not tell an older copy again.
    private(set) var isCopiedNoticeShown = false

    @ObservationIgnored private let copiedNoticeDuration: Duration = .seconds(2)
    @ObservationIgnored private var copiedNotice: Task<Void, Never>?
    @ObservationIgnored private let connection = ViewModelConnection<ContactSupportViewModel> {
        try NativeViewModels.shared.createContactSupport()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: ContactSupportUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// The back arrow and the X: the ViewModel's dismissal, or, when Koin couldn't build it, the route's own pop.
    func dismiss() {
        connection.send(orLeave: ContactSupportNavRoute.shared) { viewModel in
            viewModel.onEvent(event: ContactSupportUiEventOnDismiss.shared)
        }
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        copiedNotice?.cancel()
        connection.clear()
    }

    private func handle(_ action: ContactSupportUiAction) {
        if let openLink = action as? ContactSupportUiActionOpenLink {
            guard let url = URL(string: openLink.url) else { return }
            PlatformActions.open(url)
        } else if let copy = action as? ContactSupportUiActionCopy {
            PlatformActions.copy(copy.text)
        } else if action is ContactSupportUiActionNotifyEmailCopied {
            showCopiedNotice()
        }
    }

    private func showCopiedNotice() {
        let strings = ContactSupportText(localization: NativeLocalization.current())
        AccessibilityNotification.Announcement(strings.text("email_copied")).post()
        withAnimation { isCopiedNoticeShown = true }
        // A new copy shows the notice for its own full duration.
        copiedNotice?.cancel()
        copiedNotice = Task { @MainActor [weak self, copiedNoticeDuration] in
            try? await Task.sleep(for: copiedNoticeDuration)
            guard !Task.isCancelled else { return }
            withAnimation { self?.isCopiedNoticeShown = false }
        }
    }
}

/// Contact support: the support address, what the email will include, and the buttons to send or copy it. A page on
/// narrow windows and a dialog over the screen below on wide ones.
struct ContactSupportView: View {
    let model: ContactSupportScreenModel
    /// Over the screen below on a wide window, where it closes with an X instead of going back.
    let isDialog: Bool
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ContactSupportText(localization: localization)
        chrome(strings: strings)
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    @ViewBuilder
    private func chrome(strings: ContactSupportText) -> some View {
        if isDialog {
            SheetNavigation(
                title: strings.text("title"),
                closeTitle: strings.text("close"),
                onClose: model.dismiss
            ) {
                content(strings: strings)
            }
        } else {
            content(strings: strings)
                .pageBar { bar in
                    bar
                        .navigationTitle(strings.text("title"))
                        .inlineNavigationTitle()
                        .toolbar {
                            ToolbarItem(placement: .leadingBar) {
                                Button(action: model.dismiss) {
                                    Image(systemName: "chevron.backward")
                                }
                                .accessibilityLabel(strings.text("back"))
                            }
                        }
                }
        }
    }

    private func content(strings: ContactSupportText) -> some View {
        ContactSupportList(state: model.state, strings: strings, onEvent: model.send)
            .overlay(alignment: .bottom) {
                if model.isCopiedNoticeShown {
                    CopiedNotice(text: strings.text("email_copied"))
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
    }
}

private struct ContactSupportList: View {
    let state: ContactSupportUiState?
    let strings: ContactSupportText
    let onEvent: (ContactSupportUiEvent) -> Void

    var body: some View {
        List {
            Section {
                Label {
                    Text(strings.text("description"))
                        .foregroundStyle(.secondary)
                } icon: {
                    Image(systemName: "envelope.fill")
                        .foregroundStyle(Color.accentColor)
                }
            }
            // Over the row, not in it: beside the copy button it would read as part of what gets copied.
            Section(strings.text("email_to")) {
                HStack {
                    Text(SupportContact.shared.EMAIL)
                    Spacer()
                    Button {
                        onEvent(ContactSupportUiEventOnCopyEmailClick.shared)
                    } label: {
                        Image(systemName: "doc.on.doc")
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel(strings.text("copy_email"))
                }
            }
            if let state {
                Section(strings.text("diagnostics_header")) {
                    LabeledContent(strings.text("app_version_label"), value: state.appVersion)
                    LabeledContent(strings.text("platform_label"), value: strings.platformName(state.platform))
                    LabeledContent(strings.text("language_label"), value: strings.languageName(state))
                    LabeledContent(strings.text("account_label"), value: strings.accountText(state.accountStatusModel))
                    LabeledContent(strings.text("subscription_label"), value: strings.subscriptionText(state))
                }
            }
            Section {
                Button {
                    onEvent(ContactSupportUiEventOnSendEmailClick.shared)
                } label: {
                    Label(strings.text("open_email"), systemImage: "envelope")
                }
                Button {
                    onEvent(ContactSupportUiEventOnCopyEmailClick.shared)
                } label: {
                    Label(strings.text("copy_email"), systemImage: "doc.on.doc")
                }
            }
        }
    }
}

private struct CopiedNotice: View {
    let text: String

    var body: some View {
        Label(text, systemImage: "checkmark.circle.fill")
            .font(.subheadline.weight(.medium))
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(.regularMaterial, in: Capsule())
            .padding(.bottom, 16)
            .accessibilityHidden(true)
    }
}
