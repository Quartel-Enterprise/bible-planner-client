import Shared
import SwiftUI

private let tileShape = RoundedRectangle(cornerRadius: 10, style: .continuous)

/// An episode's or series' 16:9 rounded tile: its thumbnail when it has one, pulsing as a skeleton while it loads; a
/// wash of the accent with `content` centered on it only when there is no picture or it couldn't load (the row beside
/// the tile says what `content` shows), and `overlays` laid over the whole tile.
private struct EpisodeArt<Content: View, Overlays: View>: View {
    let imageUrl: String?
    @ViewBuilder let content: Content
    @ViewBuilder let overlays: Overlays

    @State private var image: PlatformImage?
    /// The URL whose download failed, so its tile falls back to its own art instead of loading forever.
    @State private var failedUrl: String?

    private var isLoading: Bool {
        imageUrl != nil && image == nil && failedUrl != imageUrl
    }

    init(imageUrl: String?, @ViewBuilder content: () -> Content, @ViewBuilder overlays: () -> Overlays) {
        self.imageUrl = imageUrl
        self.content = content()
        self.overlays = overlays()
        // A picture already kept draws on the first frame, so a reused row doesn't flash the placeholder.
        _image = State(initialValue: imageUrl.flatMap { EpisodeSceneImages.thumbnails.cachedImage(forKey: $0) })
    }

    var body: some View {
        Color.clear
            .aspectRatio(16 / 9, contentMode: .fit)
            .background {
                // The tile's own wash only where there is no picture, so the loading skeleton never shows it.
                if image == nil, !isLoading {
                    LinearGradient(
                        colors: [Color.accentColor.opacity(0.32), Color.accentColor.opacity(0.12)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                    .background(.fill.tertiary)
                }
            }
            .overlay {
                if let image {
                    Image(platformImage: image)
                        .resizable()
                        .scaledToFill()
                }
            }
            .overlay {
                if isLoading {
                    SkeletonBlock(cornerRadius: 0)
                }
            }
            .overlay { overlays }
            .overlay {
                if image == nil, !isLoading {
                    content
                }
            }
            .clipShape(tileShape)
            .accessibilityHidden(true)
            // A reused tile swaps its picture at once, so it never shows the previous episode's for a frame.
            .onChange(of: imageUrl) { _, newUrl in
                image = newUrl.flatMap { EpisodeSceneImages.thumbnails.cachedImage(forKey: $0) }
            }
            // Thumbnails are public and immutable, so the URL is their cache key too.
            .task(id: imageUrl) {
                guard let imageUrl else {
                    image = nil
                    return
                }
                image = EpisodeSceneImages.thumbnails.cachedImage(forKey: imageUrl)
                if image == nil, EpisodeSceneImages.thumbnails.hasFailed(imageUrl) {
                    failedUrl = imageUrl
                    return
                }
                if image == nil {
                    let loaded = await EpisodeSceneImages.thumbnails.image(for: imageUrl, key: imageUrl)
                    // The download isn't cancelled with the task, so a newer URL's picture is never replaced by it.
                    guard !Task.isCancelled else { return }
                    image = loaded
                    if loaded == nil {
                        failedUrl = imageUrl
                    }
                }
            }
    }
}

/// An episode's tile: its number on a seal, a lock for a Pro episode, a check once heard, and how far it was heard.
/// Decorative: the row beside it says all of that to VoiceOver.
struct EpisodeTile: View {
    let episodeNumber: Int32
    let progressPercent: Int32
    let isFinished: Bool
    let isLocked: Bool
    let imageUrl: String?

    var body: some View {
        EpisodeArt(imageUrl: imageUrl) {
            Text("\(episodeNumber)")
                .font(.subheadline.weight(.bold).monospacedDigit())
                .foregroundStyle(.primary)
                .lineLimit(1)
                .minimumScaleFactor(0.6)
                .frame(width: 30, height: 30)
                .background(Color(uiColor: .systemBackground), in: Circle())
        } overlays: {
            // A scrim, so the white lock reads on the light tile too.
            Color.black.opacity(isLocked ? 0.45 : 0)
                .overlay(alignment: .topTrailing) {
                    // Both badges share a corner, so a locked episode shows its lock even once heard.
                    if isLocked {
                        Image(systemName: "lock.fill")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.white)
                            .padding(6)
                    } else if isFinished {
                        Image(systemName: "checkmark.circle.fill")
                            .font(.footnote)
                            .foregroundStyle(Color.accentColor)
                            .background(Color(uiColor: .systemBackground), in: Circle())
                            .padding(5)
                    }
                }
                .overlay(alignment: .bottom) {
                    if !isFinished, progressPercent > 0 {
                        ProgressBar(fraction: CGFloat(min(max(progressPercent, 0), 100)) / 100)
                    }
                }
        }
    }
}

/// How far an episode was heard, along the tile's bottom edge.
private struct ProgressBar: View {
    let fraction: CGFloat

    var body: some View {
        Color.accentColor.opacity(0.25)
            .overlay(alignment: .leading) {
                GeometryReader { proxy in
                    Color.accentColor
                        .frame(width: proxy.size.width * fraction)
                }
            }
            .frame(height: 3)
    }
}

/// A series' tile, decorative: the row beside it names the series. Its picture stays under its cover, which draws nothing
/// until it moves and is then the same drawing in the same place.
struct EpisodeSeriesTile: View {
    let imageUrl: String?
    /// The book whose series' cover moves over the picture, nil where it stays still.
    let movingCover: BookId?

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        EpisodeArt(imageUrl: imageUrl) {
            Image(systemName: "play.tv")
                .font(.title3)
                .foregroundStyle(Color.accentColor)
        } overlays: {
            EmptyView()
        }
        .overlay {
            // Not there at all while it can't move: `CoverView` follows Reduce Motion too, but asks for the files first.
            // Over a picture that failed to load as well: the cover says more than the tile's icon.
            if let movingCover, imageUrl != nil, !reduceMotion {
                CoverView(cover: CoverKey(book: movingCover, kind: .series), isAnimated: true)
                    .clipShape(tileShape)
            }
        }
    }
}
