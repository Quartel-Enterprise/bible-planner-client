import Observation
import Shared
import SwiftUI

/// Keeps the contact support ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class ContactSupportScreenModel {
    private(set) var state: ContactSupportUiState? = nil
    /// Goes up by one on each `NotifyEmailCopied` action, so the view shows that the address was copied.
    private(set) var emailCopiedCount = 0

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
        connection.clear()
    }

    private func handle(_ action: ContactSupportUiAction) {
        if let openLink = action as? ContactSupportUiActionOpenLink {
            guard let url = URL(string: openLink.url) else { return }
            PlatformActions.open(url)
        } else if let copy = action as? ContactSupportUiActionCopy {
            PlatformActions.copy(copy.text)
        } else if action is ContactSupportUiActionNotifyEmailCopied {
            emailCopiedCount += 1
        }
    }
}

/// Contact support: the support address, what the email will include, and the buttons to send or copy it. A page on
/// narrow windows and a dialog over the screen below on wide ones.
struct ContactSupportView: View {
    private let copiedNoticeDuration: Duration = .seconds(2)

    let model: ContactSupportScreenModel
    /// Over the screen below on a wide window, where it closes with an X instead of going back.
    let isDialog: Bool
    @State private var localization = NativeLocalization.current()
    /// The copy the notice is for, 0 until this view sees one: the model outlives the view, which a window resized
    /// between the page and the dialog builds anew, and an older copy shows no notice there.
    @State private var noticedCopy = 0
    @State private var isCopiedNoticeShown = false

    var body: some View {
        let strings = ContactSupportText(localization: localization)
        chrome(strings: strings)
            .onChange(of: model.emailCopiedCount) { _, count in noticedCopy = count }
            .task(id: noticedCopy) {
                guard noticedCopy > 0 else { return }
                AccessibilityNotification.Announcement(strings.text("email_copied")).post()
                withAnimation { isCopiedNoticeShown = true }
                // Cancelled by a new copy, which shows the notice for its own full duration.
                try? await Task.sleep(for: copiedNoticeDuration)
                guard !Task.isCancelled else { return }
                withAnimation { isCopiedNoticeShown = false }
            }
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
                if isCopiedNoticeShown {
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
