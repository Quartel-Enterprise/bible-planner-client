import libwebp
import UIKit

/// watchOS is the one Apple system that opens no WebP, which is what the server's pictures are.
enum WatchWebpDecoder {
    /// The widest watch's screen in pixels, rounded up: a whole picture would take several times the memory.
    private static let maxWidth: Int32 = 480

    static func decode(_ data: Data) -> UIImage? {
        var config = WebPDecoderConfig()
        guard WebPInitDecoderConfig(&config) != 0 else { return nil }
        let isDecoded = data.withUnsafeBytes { buffer -> Bool in
            guard let bytes = buffer.bindMemory(to: UInt8.self).baseAddress,
                  WebPGetFeatures(bytes, buffer.count, &config.input) == VP8_STATUS_OK else { return false }
            let width = min(config.input.width, maxWidth)
            config.options.use_scaling = 1
            config.options.scaled_width = width
            let height = Int(config.input.height) * Int(width) / Int(config.input.width)
            config.options.scaled_height = Int32(max(height, 1))
            config.output.colorspace = MODE_rgbA
            return WebPDecode(bytes, buffer.count, &config) == VP8_STATUS_OK
        }
        defer { WebPFreeDecBuffer(&config.output) }
        return isDecoded ? createImage(config.output) : nil
    }

    private static func createImage(_ output: WebPDecBuffer) -> UIImage? {
        let pixels = output.u.RGBA
        guard let bytes = pixels.rgba,
              let provider = CGDataProvider(data: Data(bytes: bytes, count: pixels.size) as CFData) else { return nil }
        return CGImage(
            width: Int(output.width),
            height: Int(output.height),
            bitsPerComponent: 8,
            bitsPerPixel: 32,
            bytesPerRow: Int(pixels.stride),
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.premultipliedLast.rawValue),
            provider: provider,
            decode: nil,
            shouldInterpolate: true,
            intent: .defaultIntent
        ).map(UIImage.init(cgImage:))
    }
}
