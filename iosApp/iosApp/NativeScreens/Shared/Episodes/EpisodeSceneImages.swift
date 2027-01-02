import Foundation
import Shared

/// The pictures of an episode's scenes, kept in memory while the app runs. Each fetch of an episode signs its files'
/// URLs with a new grant, so a picture is kept by the scene's `imageCacheKey`, its URL without the grant: keyed by the
/// whole URL, a renewed grant would download and fade in the same picture again.
@MainActor
final class EpisodeSceneImages {
    // About a dozen full-screen pictures: an episode's scenes, and the next one's first.
    static let shared = EpisodeSceneImages(countLimit: 12, thumbnailSize: nil)
    /// The lists' small thumbnails, kept apart so scrolling a long list neither drops them at once nor evicts the
    /// player's scenes. Kept at about the largest tile's pixels, so 200 of them don't hold full-size bitmaps.
    static let thumbnails = EpisodeSceneImages(countLimit: 200, thumbnailSize: CGSize(width: 640, height: 360))

    private let cache = NSCache<NSString, PlatformImage>()
    /// Downloads under way by their URL, so two scenes of the same picture fetch it once, while a renewed grant
    /// fetches again rather than waiting on a download of the old one, which may be failing.
    private var loads: [String: Task<PlatformImage?, Never>] = [:]
    /// When each URL's download last failed, so a picture the Worker doesn't have isn't asked for on every scroll;
    /// after a minute it is tried again, so one that failed offline comes back once the connection does.
    private var failures: [String: Date] = [:]
    private static let failureMemory: TimeInterval = 60
    private let thumbnailSize: CGSize?

    private init(countLimit: Int, thumbnailSize: CGSize?) {
        cache.countLimit = countLimit
        self.thumbnailSize = thumbnailSize
    }

    func hasFailed(_ url: String) -> Bool {
        failures[url].map { Date().timeIntervalSince($0) < Self.failureMemory } ?? false
    }

    func cachedImage(forKey key: String) -> PlatformImage? {
        cache.object(forKey: key as NSString)
    }

    func image(for url: String, key: String) async -> PlatformImage? {
        if let image = cache.object(forKey: key as NSString) {
            return image
        }
        if let load = loads[url] {
            return await load.value
        }
        let thumbnailSize = self.thumbnailSize
        let load = Task<PlatformImage?, Never> {
            guard let remoteUrl = URL(string: url),
                  let response = try? await URLSession.shared.data(from: remoteUrl) else { return nil }
            return await Self.decoded(response.0, thumbnailSize: thumbnailSize)
        }
        loads[url] = load
        let image = await load.value
        loads[url] = nil
        if let image {
            cache.setObject(image, forKey: key as NSString)
        } else {
            failures[url] = Date()
        }
        return image
    }

    /// Decoded off the main thread, so the scene's fade doesn't stutter while a large picture decodes on first draw.
    nonisolated private static func decoded(_ data: Data, thumbnailSize: CGSize?) async -> PlatformImage? {
        guard let image = PlatformImage(data: data) else { return nil }
        #if os(iOS)
        if let thumbnailSize {
            return await image.byPreparingThumbnail(ofSize: thumbnailSize) ?? image
        }
        return await image.byPreparingForDisplay() ?? image
        #else
        return image
        #endif
    }
}
