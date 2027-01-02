import PhotosUI
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif
import UniformTypeIdentifiers

/// Writes a picked photo to a temporary JPEG the crop screen and the share composer can read: upright, and no larger
/// than the crop screen decodes, so an HEIC or a rotated camera photo reads the same as on the other platforms.
enum PickedPhotoFile {
    /// The longest side the shared crop screen draws (`MAX_IMAGE_DIMENSION_PX` in `:core:image`'s `ImageCap.kt`).
    private static let maxDimension: CGFloat = 2048
    private static let jpegQuality: CGFloat = 0.9

    static func write(data: Data) -> URL? {
        if let image = PlatformImage(data: data), let url = write(image: image) {
            return url
        }
        // Not an image UIKit reads: the shared screens report it as unreadable.
        return save(data)
    }

    static func write(image: PlatformImage) -> URL? {
        let pixels = pixelSize(of: image)
        let longestSide = max(pixels.width, pixels.height)
        guard longestSide > 0 else { return nil }
        let scale = min(1, maxDimension / longestSide)
        let size = CGSize(width: pixels.width * scale, height: pixels.height * scale)
        return jpegData(of: image, size: size).flatMap(save)
    }

    /// The photo's size in pixels. A UIImage read from data has a scale of 1, so its size is in pixels already; an
    /// NSImage's size is in points from the file's resolution (a 144 dpi photo reads at half its pixels).
    private static func pixelSize(of image: PlatformImage) -> CGSize {
        #if os(iOS)
        return image.size
        #else
        var largest = CGSize.zero
        for representation in image.representations {
            let width = CGFloat(representation.pixelsWide)
            let height = CGFloat(representation.pixelsHigh)
            if width * height > largest.width * largest.height {
                largest = CGSize(width: width, height: height)
            }
        }
        return largest.width > 0 && largest.height > 0 ? largest : image.size
        #endif
    }

    #if os(iOS)
    private static func jpegData(of image: UIImage, size: CGSize) -> Data? {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        // Drawing applies the photo's orientation, so the pixels come out upright.
        let upright = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
        return upright.jpegData(compressionQuality: jpegQuality)
    }
    #else
    private static func jpegData(of image: NSImage, size: CGSize) -> Data? {
        guard let bitmap = NSBitmapImageRep(
            bitmapDataPlanes: nil,
            pixelsWide: Int(size.width),
            pixelsHigh: Int(size.height),
            bitsPerSample: 8,
            samplesPerPixel: 4,
            hasAlpha: true,
            isPlanar: false,
            colorSpaceName: .deviceRGB,
            bytesPerRow: 0,
            bitsPerPixel: 0
        ) else { return nil }
        NSGraphicsContext.saveGraphicsState()
        NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: bitmap)
        image.draw(in: CGRect(origin: .zero, size: size))
        NSGraphicsContext.restoreGraphicsState()
        return bitmap.representation(using: .jpeg, properties: [.compressionFactor: jpegQuality])
    }
    #endif

    private static let filePrefix = "profile-photo-"

    /// The crop screen reads the file after this sheet is gone, so the photos picked before are deleted here instead.
    private static func save(_ data: Data) -> URL? {
        deleteEarlierFiles()
        let url = FileManager.default.temporaryDirectory
            .appendingPathComponent("\(filePrefix)\(UUID().uuidString)")
            .appendingPathExtension("jpg")
        do {
            try data.write(to: url, options: .atomic)
            return url
        } catch {
            return nil
        }
    }
}

private extension PickedPhotoFile {
    static func deleteEarlierFiles() {
        let fileManager = FileManager.default
        let directory = fileManager.temporaryDirectory
        let names = (try? fileManager.contentsOfDirectory(atPath: directory.path)) ?? []
        for name in names where name.hasPrefix(filePrefix) {
            try? fileManager.removeItem(at: directory.appendingPathComponent(name))
        }
    }
}
