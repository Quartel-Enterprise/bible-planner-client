import SwiftUI
import UIKit

/// A picture of the server's, whole across the screen.
enum WatchCover: Equatable {
    /// Its place is kept, so the controls don't move when it arrives.
    case loading
    case loaded(UIImage)
    /// With no picture, or once it couldn't load, the screens keep their text alone.
    case missing

    /// The decoded ones, about half a megabyte each: without them, each screen that opens would decode its own again.
    private static let decoded: NSCache<NSString, UIImage> = {
        let cache = NSCache<NSString, UIImage>()
        cache.countLimit = 10
        return cache
    }()

    static func initial(url: String?) -> WatchCover {
        guard let url else { return .missing }
        return decoded.object(forKey: url as NSString).map(WatchCover.loaded) ?? .loading
    }

    /// Nil when it was canceled, which says nothing about the picture. The system keeps the ones already downloaded.
    static func load(url: String?) async -> WatchCover? {
        guard let url, let address = URL(string: url) else { return .missing }
        do {
            let (data, response) = try await URLSession.shared.data(from: address)
            guard isServed(response), let image = WatchWebpDecoder.decode(data) else {
                return .missing
            }
            decoded.setObject(image, forKey: url as NSString)
            return .loaded(image)
        } catch {
            return Task.isCancelled ? nil : .missing
        }
    }

    private static func isServed(_ response: URLResponse) -> Bool {
        #if DEBUG
        // The store captures' sample has its picture in a file, whose response has no status.
        if response.url?.isFileURL == true { return true }
        #endif
        return (response as? HTTPURLResponse)?.statusCode == 200
    }
}

/// The picture shaded at the top for the clock, and fading out under the text below it.
struct WatchCoverImage: View {
    static let aspectRatio: CGFloat = 16 / 9
    /// The `topShade` of a picture with the clock over it.
    static let clockShade = 0.5

    let cover: WatchCover
    let width: CGFloat
    /// How dark its top edge is: black for one further down a list, with no clock over it.
    let topShade: Double

    /// On the always-on screen the picture would stay lit for the whole episode.
    @Environment(\.isLuminanceReduced) private var isLuminanceReduced

    var body: some View {
        ZStack {
            Color.black
            if case let .loaded(image) = cover, !isLuminanceReduced {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            }
        }
        .frame(width: width, height: width / Self.aspectRatio)
        .overlay {
            LinearGradient(
                stops: [
                    .init(color: .black.opacity(topShade), location: 0),
                    .init(color: .clear, location: 0.3),
                    .init(color: .clear, location: 0.5),
                    .init(color: .black, location: 0.95),
                ],
                startPoint: .top,
                endPoint: .bottom
            )
        }
        .clipped()
        // One layer, or an opacity over it would let the picture through the black it fades into.
        .compositingGroup()
        .accessibilityHidden(true)
    }
}

extension View {
    /// Loads the picture of `url` into `cover`, again for each new one.
    func watchCover(_ cover: Binding<WatchCover>, url: String?) -> some View {
        modifier(WatchCoverLoader(cover: cover, url: url))
    }
}

/// `task` runs again each time the view reappears, as when a screen over it closes, so a picture already loaded stays.
private struct WatchCoverLoader: ViewModifier {
    @Binding var cover: WatchCover
    let url: String?

    @State private var coverUrl: String?

    func body(content: Content) -> some View {
        content.task(id: url) {
            if coverUrl != url {
                coverUrl = url
                cover = .initial(url: url)
            }
            if case .loaded = cover { return }
            // Canceled after its download, it would replace the cover of the next url.
            if let loaded = await WatchCover.load(url: url), !Task.isCancelled { cover = loaded }
        }
    }
}
