import Observation
import Shared
import SwiftUI

/// Keeps the contact support ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class ContactSupportScreenModel {
    private(set) var state: ContactSupportUiState? = nil
    let copiedNotice = CopiedNoticeModel()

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
        copiedNotice.clear()
        connection.clear()
    }

    private func handle(_ action: ContactSupportUiAction) {
        if let openLink = action as? ContactSupportUiActionOpenLink {
            guard let url = URL(string: openLink.url) else { return }
            PlatformActions.open(url)
        } else if let openWhatsApp = action as? ContactSupportUiActionOpenWhatsApp {
            guard let url = URL(string: openWhatsApp.url) else { return }
            PlatformActions.open(url)
        } else if let copy = action as? ContactSupportUiActionCopy {
            PlatformActions.copy(copy.text)
        } else if action is ContactSupportUiActionNotifyEmailCopied {
            copiedNotice.show(ContactSupportText(localization: .current()).text("email_copied"))
        }
    }
}

/// Contact support: the support address, what the message will include, and the buttons to write it. A page on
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
            .copiedNotice(model.copiedNotice)
    }
}

private struct ContactSupportList: View {
    let state: ContactSupportUiState?
    let strings: ContactSupportText
    let onEvent: (ContactSupportUiEvent) -> Void

    private var hasWhatsApp: Bool {
        state?.whatsAppNumber != nil
    }

    var body: some View {
        List {
            Section {
                Label {
                    Text(strings.text(hasWhatsApp ? "channels_description" : "description"))
                        .foregroundStyle(.secondary)
                } icon: {
                    Image(systemName: hasWhatsApp ? "bubble.left.fill" : "envelope.fill")
                        .foregroundStyle(Color.accentColor)
                }
            }
            // Over the row, not in it: beside the copy button it would read as part of what gets copied.
            Section(strings.text(hasWhatsApp ? "address_label" : "email_to")) {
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
                Section(strings.text(hasWhatsApp ? "message_diagnostics_header" : "diagnostics_header")) {
                    LabeledContent(strings.text("app_version_label"), value: state.appVersion)
                    LabeledContent(strings.text("platform_label"), value: strings.platformName(state.platform))
                    LabeledContent(strings.text("language_label"), value: strings.languageName(state))
                    LabeledContent(
                        strings.text(hasWhatsApp ? "email_only_account_label" : "account_label"),
                        value: strings.accountText(state.accountStatusModel)
                    )
                    LabeledContent(strings.text("subscription_label"), value: strings.subscriptionText(state))
                }
            }
            if hasWhatsApp {
                Section {
                    ContactSupportChannelButtons(strings: strings, onEvent: onEvent)
                        .listRowInsets(EdgeInsets())
                        .listRowBackground(Color.clear)
                }
            } else {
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
}

/// The two ways to write, side by side with the same weight, or one above the other with a large text, which would cut
/// their names.
private struct ContactSupportChannelButtons: View {
    let strings: ContactSupportText
    let onEvent: (ContactSupportUiEvent) -> Void
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    #if os(macOS)
    // The Mac's text is smaller, and a larger glyph would make this button taller than the one beside it.
    private let glyphSize: CGFloat = 16
    #else
    @ScaledMetric(relativeTo: .body) private var glyphSize: CGFloat = 20
    #endif

    var body: some View {
        let layout = dynamicTypeSize >= .xxLarge
            ? AnyLayout(VStackLayout(spacing: 8))
            : AnyLayout(HStackLayout(spacing: 8))
        layout {
            button("whatsapp", event: ContactSupportUiEventOnWhatsAppClick.shared) {
                Image("WhatsAppGlyph")
                    .resizable()
                    .scaledToFit()
                    .frame(width: glyphSize, height: glyphSize)
            }
            button("email", event: ContactSupportUiEventOnSendEmailClick.shared) {
                Image(systemName: "envelope")
            }
        }
        .buttonStyle(.borderedProminent)
        .buttonBorderShape(.capsule)
        .controlSize(.large)
    }

    private func button(
        _ name: String,
        event: ContactSupportUiEvent,
        @ViewBuilder icon: () -> some View
    ) -> some View {
        let icon = icon()
        return Button {
            onEvent(event)
        } label: {
            // Not a Label: inside a List its icon takes the accent color, the button's own.
            HStack(spacing: 8) {
                icon.accessibilityHidden(true)
                Text(strings.text(name)).lineLimit(1)
            }
            .frame(maxWidth: .infinity)
        }
    }
}
