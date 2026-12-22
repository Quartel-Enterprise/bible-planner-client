import Observation
import Shared
import SwiftUI

/// A QR code image that ships as a shared module's bundled file, read and decoded once for the sheet that shows it.
@Observable
final class QrCodeImageModel {
    private(set) var image: PlatformImage?
    @ObservationIgnored private let read: @MainActor () async -> Data?
    @ObservationIgnored private var loading: Task<Void, Never>?

    /// `read` returns the image's bytes, or nil when the read failed.
    init(_ read: @escaping @MainActor () async -> Data?) {
        self.read = read
    }

    /// Runs on the main actor, which Kotlin suspend functions called from Swift require.
    @MainActor
    func load() async {
        if image != nil { return }
        if let loading {
            await loading.value
            return
        }
        let task = Task { @MainActor in
            if let data = await read() {
                self.image = PlatformImage(data: data)
            }
        }
        loading = task
        await task.value
        loading = nil
    }
}

/// A QR code to scan, dark on white in either appearance so cameras and banking apps read it best; a spinner until
/// it loads.
struct QrCodeImage: View {
    let image: PlatformImage?
    let size: CGFloat
    let accessibilityLabel: String

    var body: some View {
        Group {
            if let image {
                // The code is a small bitmap; scaling it without smoothing keeps its modules sharp.
                Image(platformImage: image)
                    .interpolation(.none)
                    .resizable()
                    .scaledToFit()
            } else {
                ProgressView()
            }
        }
        .frame(width: size, height: size)
        .padding(16)
        .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
        .accessibilityElement()
        .accessibilityLabel(accessibilityLabel)
        .accessibilityAddTraits(.isImage)
    }
}
