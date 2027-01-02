import Shared
import SwiftUI

/// The chapter didn't fit on the device: the way to free up space, and the text in a version already here.
struct StorageFailureView: View {
    let onManageVersions: () -> Void
    let onRetry: () -> Void
    let onReadDownloaded: (() -> Void)?
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ConnectionText(localization: localization)
        GeometryReader { proxy in
            ScrollView {
                VStack(spacing: 12) {
                    ConnectionAnimationView(illustration: .noStorage)
                        .frame(maxWidth: proxy.size.height < 420 ? 120 : 260)
                    Text(strings.withDevice("storage_title"))
                        .font(.title2.bold())
                        .accessibilityAddTraits(.isHeader)
                    Text(strings.text("storage_message"))
                        .foregroundStyle(.secondary)
                    freeSpaceButton(strings: strings)
                        .padding(.top, 4)
                    if let onReadDownloaded {
                        Button(strings.text("read_downloaded"), action: onReadDownloaded)
                    }
                    Button(strings.text("retry_now"), action: onRetry)
                        .font(.footnote)
                        .buttonStyle(.borderless)
                }
                .multilineTextAlignment(.center)
                .padding(24)
                .frame(maxWidth: 480)
                .frame(maxWidth: .infinity, minHeight: proxy.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .followingAppLanguage($localization)
        .onAppear(perform: ConnectionFailurePresence.shared.appear)
        .onDisappear(perform: ConnectionFailurePresence.shared.disappear)
    }

    private func freeSpaceButton(strings: ConnectionText) -> some View {
        #if os(iOS)
        // iOS opens no settings but the app's own, so the space comes from the versions the app keeps.
        ConnectionFilledButton(title: strings.text("manage_versions"), action: onManageVersions)
        #else
        ConnectionFilledButton(title: strings.text("free_space")) {
            guard let url = URL(string: "x-apple.systempreferences:com.apple.settings.Storage") else { return }
            PlatformActions.open(url)
        }
        #endif
    }
}
