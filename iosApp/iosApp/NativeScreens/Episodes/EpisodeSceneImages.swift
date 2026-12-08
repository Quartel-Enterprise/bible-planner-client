import Foundation
import Shared

/// The pictures of an episode's scenes, kept in memory while the app runs. Each fetch of an episode signs its files'
/// URLs with a new grant, so a picture is kept by its URL without the grant (`NativeEpisodePlayer.getImageCacheKey`):
/// keyed by the whole URL, a renewed grant would download and fade in the same picture again.
@MainActor
final class EpisodeSceneImages {
    static let shared = EpisodeSceneImages()

    private let cache = NSCache<NSString, PlatformImage>()
    /// Downloads under way, so two scenes of the same picture fetch it once.
    private var loads: [String: Task<PlatformImage?, Never>] = [:]

    private init() {
        // About a dozen full-screen pictures: an episode's scenes, and the next one's first.
        cache.countLimit = 12
    }

    nonisolated static func cacheKey(for url: String) -> String {
        NativeEpisodePlayer.shared.getImageCacheKey(url: url)
    }

    func cachedImage(for url: String) -> PlatformImage? {
        cache.object(forKey: Self.cacheKey(for: url) as NSString)
    }

    func image(for url: String) async -> PlatformImage? {
        let key = Self.cacheKey(for: url)
        if let image = cache.object(forKey: key as NSString) {
            return image
        }
        if let load = loads[key] {
            return await load.value
        }
        let load = Task<PlatformImage?, Never> {
            guard let remoteUrl = URL(string: url),
                  let response = try? await URLSession.shared.data(from: remoteUrl) else { return nil }
            return await Self.decoded(response.0)
        }
        loads[key] = load
        let image = await load.value
        loads[key] = nil
        if let image {
            cache.setObject(image, forKey: key as NSString)
        }
        return image
    }

    /// Decoded off the main thread, so the scene's fade doesn't stutter while a large picture decodes on first draw.
    nonisolated private static func decoded(_ data: Data) async -> PlatformImage? {
        guard let image = PlatformImage(data: data) else { return nil }
        #if os(iOS)
        return await image.byPreparingForDisplay() ?? image
        #else
        return image
        #endif
    }
}
