import Shared
import SwiftUI

extension QrCodeImageModel {
    /// The PIX QR code image, drawn by the sheet and shared as it is.
    static func pix() -> QrCodeImageModel {
        QrCodeImageModel { try? await NativePixQrImage.shared.load() }
    }

    /// Shares the image the sheet shows; reads it through the shared share only if it never loaded.
    @MainActor
    func sharePix(message: String) async {
        await load()
        if let image {
            PlatformActions.share(message: message, image: image)
        } else {
            try? await PixQrCode.shared.share(message: message)
        }
    }
}

/// The PIX QR code to scan with a banking app, dark on white in either appearance so the apps read it best.
struct PixQrView: View {
    private let codeSize: CGFloat = 232

    let qrImage: QrCodeImageModel
    let onEvent: (any PixQrUiEvent) -> Void
    /// Read once: the sheet covers the screen, so the app language screen can't open while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = DonationText(localization: localization)
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    QrCodeImage(
                        image: qrImage.image,
                        size: codeSize,
                        accessibilityLabel: strings.text("pix_qr_description")
                    )
                    Text(strings.text("pix_qr_instruction"))
                        .font(.callout)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                }
                .padding(24)
                .frame(maxWidth: .infinity)
            }
            .sheetNavigationTitle(strings.text("pix_qr_title"))
            .inlineNavigationTitle()
            .toolbar {
                #if os(macOS)
                // Before the X, which keeps the corner every sheet of the Mac closes from. In .primaryAction or
                // .automatic it goes after it; here no button takes Escape, which reaches the sheet's controller.
                ToolbarItem(placement: .cancellationAction) {
                    shareButton(label: strings.text("share"))
                }
                #endif
                ToolbarItem(placement: .cancellationAction) {
                    SheetCloseButton(label: strings.text("close")) {
                        onEvent(PixQrUiEventDismiss.shared)
                    }
                }
                #if os(iOS)
                ToolbarItem(placement: .trailingBar) {
                    shareButton(label: strings.text("share"))
                }
                #endif
            }
        }
        .environment(\.locale, localization.locale)
        .task {
            await qrImage.load()
        }
    }

    private func shareButton(label: String) -> some View {
        Button {
            onEvent(PixQrUiEventShare.shared)
        } label: {
            Label(label, systemImage: "square.and.arrow.up")
        }
    }
}
