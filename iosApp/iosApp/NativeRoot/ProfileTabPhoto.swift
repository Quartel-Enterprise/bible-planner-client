import Foundation
import ImageIO
import Observation
import Shared
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// The signed in account's photo for the Profile tab, cut into a circle at a tab icon's size; nil without a photo, so
/// the tab keeps its symbol.
@Observable
final class ProfileTabPhoto {
    /// The photo once it is ready. A failed download keeps the one already shown, so a photo just picked stays while
    /// its uploaded copy can't be fetched.
    private(set) var image: PlatformImage?

    @ObservationIgnored private var pendingBytes: KotlinByteArray?
    @ObservationIgnored private var remoteUrl: String?
    @ObservationIgnored private var load: Task<Void, Never>?

    /// Shows the photo of `avatar`: a picked one from its bytes, a remote one once it downloads.
    func show(_ avatar: AvatarSource) {
        if let pending = avatar as? AvatarSourcePending {
            // The same picked photo comes with every profile state: compared by reference, its bytes aren't read again.
            guard pending.bytes !== pendingBytes else { return }
            start(pendingBytes: pending.bytes, remoteUrl: nil) {
                NativeBytes.shared.toData(bytes: pending.bytes)
            }
        } else if let url = NativeAvatar.shared.getPhotoUrl(avatar: avatar) {
            guard url != remoteUrl, let remote = URL(string: url) else { return }
            start(pendingBytes: nil, remoteUrl: url) { await Self.download(remote) }
        } else {
            clear()
            pendingBytes = nil
            remoteUrl = nil
            image = nil
        }
    }

    func clear() {
        load?.cancel()
        load = nil
    }

    private func start(pendingBytes: KotlinByteArray?, remoteUrl: String?, data: @escaping () async -> Data?) {
        clear()
        self.pendingBytes = pendingBytes
        self.remoteUrl = remoteUrl
        load = Task { @MainActor [weak self] in
            guard let photo = await Self.circle(of: data()), !Task.isCancelled else { return }
            self?.image = photo
        }
    }

    /// Waits this long before each new try: the state isn't sent again when the network comes back, so a download that
    /// failed is tried again on its own.
    private static let retryDelays: [Duration] = [.seconds(5), .seconds(30), .seconds(120)]

    private static func download(_ url: URL) async -> Data? {
        for delay in [Duration.zero] + retryDelays {
            if delay > .zero {
                try? await Task.sleep(for: delay)
            }
            guard !Task.isCancelled else { return nil }
            if let (data, response) = try? await URLSession.shared.data(from: url),
               (response as? HTTPURLResponse).map({ (200..<300).contains($0.statusCode) }) ?? true {
                return data
            }
        }
        return nil
    }

    /// The tab bar draws a symbol about this size; the Mac's sidebar, a smaller one.
    #if os(iOS)
    private static let side: CGFloat = 26
    #else
    private static let side: CGFloat = 18
    #endif
    /// Pixels per point of the drawn circle, enough for every screen the apps run on.
    private static let pixelsPerPoint: CGFloat = 3

    /// The photo filling a circle in a small bitmap, kept in its own colors (a tab tints a template image, which would
    /// flatten a photo). Read at the circle's size and drawn off the main thread, so a large photo is never decoded in
    /// full; nil for data that isn't an image.
    private static func circle(of data: Data?) async -> PlatformImage? {
        guard let data else { return nil }
        let task = Task.detached(priority: .userInitiated) { () -> CGImage? in
            let pixels = side * pixelsPerPoint
            guard let source = CGImageSourceCreateWithData(data as CFData, nil),
                  let photo = CGImageSourceCreateThumbnailAtIndex(source, 0, [
                      kCGImageSourceCreateThumbnailFromImageAlways: true,
                      kCGImageSourceCreateThumbnailWithTransform: true,
                      kCGImageSourceThumbnailMaxPixelSize: pixels * 2,
                  ] as CFDictionary),
                  photo.width > 0, photo.height > 0,
                  let context = CGContext(
                      data: nil,
                      width: Int(pixels),
                      height: Int(pixels),
                      bitsPerComponent: 8,
                      bytesPerRow: 0,
                      space: CGColorSpaceCreateDeviceRGB(),
                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
                  ) else { return nil }
            let width = CGFloat(photo.width)
            let height = CGFloat(photo.height)
            let scale = max(pixels / width, pixels / height)
            let frame = CGRect(
                x: (pixels - width * scale) / 2,
                y: (pixels - height * scale) / 2,
                width: width * scale,
                height: height * scale
            )
            context.interpolationQuality = .high
            context.addEllipse(in: CGRect(x: 0, y: 0, width: pixels, height: pixels))
            context.clip()
            context.draw(photo, in: frame)
            return context.makeImage()
        }
        guard let circle = await task.value else { return nil }
        #if os(iOS)
        return UIImage(cgImage: circle, scale: pixelsPerPoint, orientation: .up).withRenderingMode(.alwaysOriginal)
        #else
        let image = NSImage(cgImage: circle, size: CGSize(width: side, height: side))
        image.isTemplate = false
        return image
        #endif
    }
}
