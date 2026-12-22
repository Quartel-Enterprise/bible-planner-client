import Shared
import SwiftUI

extension QrCodeImageModel {
    /// The QR code to get the phone app.
    static func mobileApp() -> QrCodeImageModel {
        QrCodeImageModel { try? await NativeMobileAppQrImage.shared.load() }
    }
}

/// The sheet a Mac's user gets the phone app from: one code that opens the phone's own store, dark on white in either
/// appearance so cameras read it best, and the App Store as a button for who would rather open the listing here.
struct MobileAppView: View {
    private let codeSize: CGFloat = 200

    let qrImage: QrCodeImageModel
    let onEvent: (any MobileAppUiEvent) -> Void
    /// Read once: the sheet covers the screen, so the app language screen can't open while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = MobileAppText(localization: localization)
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    Text(strings.text("description"))
                        .font(.callout)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                    QrCodeImage(
                        image: qrImage.image,
                        size: codeSize,
                        accessibilityLabel: strings.text("qr_description")
                    )
                    Text(strings.text("qr_instruction"))
                        .font(.callout)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                    appStoreButton(strings)
                }
                .padding(24)
                .frame(maxWidth: .infinity)
            }
            .navigationTitle(strings.text("title"))
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    SheetCloseButton(label: strings.text("close")) {
                        onEvent(MobileAppUiEventDismiss.shared)
                    }
                }
            }
        }
        .environment(\.locale, localization.locale)
        .task {
            await qrImage.load()
        }
    }

    /// The App Store alone: Apple's review refuses an app that names another mobile platform or its store, so the
    /// Mac never says them, while the code still takes any phone to its own store.
    private func appStoreButton(_ strings: MobileAppText) -> some View {
        Button {
            onEvent(MobileAppUiEventStoreClick(store: .appStore))
        } label: {
            Label(strings.text("app_store"), systemImage: "arrow.up.right")
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .controlSize(.large)
    }
}
