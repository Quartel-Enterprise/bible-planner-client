import Foundation
import Shared
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Loads the signed in account's photo for the Profile tab, cut into a circle at a tab icon's size. Hands nil without a
/// photo, or when it fails to load, so the tab keeps its symbol.
final class ProfileTabPhoto {
    private let onChange: (PlatformImage?) -> Void
    private var source: AvatarSource?
    private var download: Task<Void, Never>?

    init(onChange: @escaping (PlatformImage?) -> Void) {
        self.onChange = onChange
    }

    /// Shows the photo of `avatar`: a picked one at once, a remote one once it downloads.
    func show(_ avatar: AvatarSource) {
        if let source = source as? NSObject, source.isEqual(avatar) { return }
        source = avatar
        download?.cancel()
        download = nil
        if let pending = avatar as? AvatarSourcePending {
            update(PlatformImage(data: NativeBytes.shared.toData(bytes: pending.bytes)))
        } else if let url = NativeAvatar.shared.getPhotoUrl(avatar: avatar).flatMap(URL.init(string:)) {
            download = Task { @MainActor [weak self] in
                let data = try? await URLSession.shared.data(from: url).0
                guard !Task.isCancelled, let self else { return }
                let photo = data.flatMap(PlatformImage.init(data:))
                if photo == nil {
                    // The same photo comes again once the profile changes, so a failed download is tried again then.
                    source = nil
                }
                update(photo)
            }
        } else {
            update(nil)
        }
    }

    func clear() {
        download?.cancel()
        download = nil
    }

    private func update(_ photo: PlatformImage?) {
        onChange(photo.flatMap { Self.circle(of: $0) })
    }

    /// The tab bar draws a symbol about this size; the Mac's sidebar, a smaller one.
    #if os(iOS)
    private static let side: CGFloat = 26
    #else
    private static let side: CGFloat = 18
    #endif

    /// The photo filling a circle, kept in its own colors: a tab tints a template image, which would flatten a photo.
    /// Nil for an image without a size, which would draw nothing in place of the tab's symbol.
    private static func circle(of photo: PlatformImage) -> PlatformImage? {
        guard photo.size.width > 0, photo.size.height > 0 else { return nil }
        let size = CGSize(width: side, height: side)
        let scale = max(side / photo.size.width, side / photo.size.height)
        let drawn = CGSize(width: photo.size.width * scale, height: photo.size.height * scale)
        let frame = CGRect(
            x: (side - drawn.width) / 2,
            y: (side - drawn.height) / 2,
            width: drawn.width,
            height: drawn.height
        )
        #if os(iOS)
        let image = UIGraphicsImageRenderer(size: size).image { _ in
            UIBezierPath(ovalIn: CGRect(origin: .zero, size: size)).addClip()
            photo.draw(in: frame)
        }
        return image.withRenderingMode(.alwaysOriginal)
        #else
        let image = NSImage(size: size, flipped: false) { bounds in
            NSBezierPath(ovalIn: bounds).addClip()
            photo.draw(in: frame)
            return true
        }
        image.isTemplate = false
        return image
        #endif
    }
}
