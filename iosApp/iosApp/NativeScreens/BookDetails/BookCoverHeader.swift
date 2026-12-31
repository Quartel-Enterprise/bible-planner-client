import Shared
import SwiftUI

/// The wide cover over the top of a book's page: open where the page leaves it room, and a thumbnail in the bar, with
/// the book's name, once the page scrolled past it. Drawn over the page from the top of the screen, it takes no touch but the bar's.
struct BookCoverHeader: View {
    let picture: BookCoverPicture
    let bookName: String
    let readCount: String
    let scroll: BookCoverScroll

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        if let geometry = scroll.geometry {
            FoldingCover(
                fold: scroll.isFolded ? 1 : 0,
                scrolled: scroll.scrolled,
                headingHeight: scroll.headingHeight,
                geometry: geometry,
                picture: picture,
                bookName: bookName,
                readCount: readCount
            )
            .animation(reduceMotion ? nil : .easeInOut(duration: 0.24), value: scroll.isFolded)
            .allowsHitTesting(false)
            .overlay(alignment: .top) {
                if scroll.isFolded, geometry.bar != .window {
                    // The page goes on under the bar, where nothing hidden may be pressed.
                    Color.clear
                        .contentShape(Rectangle())
                        .frame(height: geometry.top - geometry.barTop)
                        .onTapGesture {}
                        .accessibilityHidden(true)
                        .offset(y: geometry.barTop)
                }
            }
        }
    }
}

/// `Animatable`, so each frame of the fold places the cover between its two boxes while the page goes on scrolling.
private struct FoldingCover: View, Animatable {
    /// From 0, open, to 1, the thumbnail.
    var fold: CGFloat
    let scrolled: CGFloat
    let headingHeight: CGFloat
    let geometry: BookCoverGeometry
    let picture: BookCoverPicture
    let bookName: String
    let readCount: String

    var animatableData: CGFloat {
        get { fold }
        set { fold = newValue }
    }

    private static let barTextSpacing: CGFloat = 10
    /// The room of the buttons at the bar's trailing side.
    private static let barTrailingRoom: CGFloat = 88

    var body: some View {
        let open = geometry.open(scrolled: scrolled)
        let thumbnail = geometry.thumbnail
        let box = CGRect(
            x: mix(open.minX, thumbnail.minX),
            y: mix(open.minY, thumbnail.minY),
            width: mix(open.width, thumbnail.width),
            height: mix(open.height, thumbnail.height)
        )
        ZStack(alignment: .topLeading) {
            if geometry.bar != .window {
                barBackground
            }
            // In a window the toolbar shows the thumbnail, with a cover of its own.
            if geometry.bar != .window || fold < 1 {
                art(in: box)
                    .overlay {
                        if geometry.isUnderNavigationBar, geometry.card == nil {
                            statusBarShade
                        }
                    }
                    .clipShape(RoundedRectangle(cornerRadius: mix(geometry.cornerRadius, 9), style: .continuous))
                    .offset(x: box.minX, y: box.minY)
                    .opacity(geometry.bar == .window ? 1 - fold : 1)
            }
            if geometry.bar != .window {
                barText(beside: thumbnail)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }

    private func mix(_ open: CGFloat, _ folded: CGFloat) -> CGFloat {
        open + (folded - open) * fold
    }

    /// The cover keeps its own width, and is scaled from outside: another one would have its still drawn again. The height
    /// is the one of the box, so the color always reaches the same share of what shows, cut or folded.
    private func art(in box: CGRect) -> some View {
        let size = geometry.cover.size
        let scale = max(box.width / size.width, box.height / size.height)
        return picture.cover(isPaused: fold == 1)
            .frame(width: size.width, height: min(size.height, box.height / scale))
            .scaleEffect(scale, anchor: .bottom)
            .frame(width: box.width, height: box.height, alignment: .bottom)
            .overlay(alignment: .bottomTrailing) {
                picture.check(size: mix(30, 13), padding: mix(14, 2))
            }
    }

    /// The status bar follows the appearance, not the drawing, so the drawing fades into the page's color under it.
    private var statusBarShade: some View {
        LinearGradient(
            stops: [
                .init(color: BookCoverPicture.pageColor.opacity(0.8), location: 0),
                .init(color: BookCoverPicture.pageColor.opacity(0.55), location: 0.5),
                .init(color: BookCoverPicture.pageColor.opacity(0), location: 1),
            ],
            startPoint: .top,
            endPoint: .bottom
        )
        .frame(height: geometry.top)
        .frame(maxHeight: .infinity, alignment: .top)
        .opacity(1 - fold)
    }

    /// Behind the open cover too, whose place it takes while it folds.
    private var barBackground: some View {
        let y = geometry.card == nil ? geometry.cover.minY : geometry.barTop
        let bottom = geometry.card == nil ? max(geometry.cover.maxY - scrolled, geometry.top) : geometry.top
        return BookCoverPicture.pageColor
            .frame(height: bottom - y)
            .overlay(alignment: .bottom) {
                Divider().opacity(named)
            }
            .offset(y: y)
    }

    /// How much of the name shows in the bar: beside a card it comes with the fold, and under a cover from edge to edge
    /// once the big one is gone.
    private var named: CGFloat {
        guard geometry.card == nil else { return min(max((fold - 0.6) / 0.4, 0), 1) }
        guard headingHeight > 0 else { return 0 }
        return min(max((scrolled - geometry.range - headingHeight * 0.4) / (headingHeight * 0.5), 0), 1) * fold
    }

    private func barText(beside thumbnail: CGRect) -> some View {
        let x = thumbnail.maxX + Self.barTextSpacing
        return VStack(alignment: .leading, spacing: 0) {
            Text(bookName)
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Text(readCount)
                .font(.caption)
                .foregroundStyle(.secondary)
                .monospacedDigit()
        }
        .lineLimit(1)
        // As the system's own bars do, which have no room for larger text.
        .dynamicTypeSize(...DynamicTypeSize.xxLarge)
        .frame(width: max(geometry.width - x - Self.barTrailingRoom, 0), height: thumbnail.height, alignment: .leading)
        .offset(x: x, y: thumbnail.minY + (1 - named) * 8)
        .opacity(named)
        .accessibilityHidden(named < 1)
    }
}

/// The wide cover of a book as its state says, for the page's top, its landscape and the window's toolbar.
struct BookCoverPicture {
    let key: CoverKey
    let state: BookCoverPresentationModel
    let isAnimated: Bool
    /// Set on the one cover of a screen that plays the finale, while the shared state asks for it.
    var finale: BookCoverFinale?
    var onUnreadableChange: (Bool) -> Void = { _ in }

    /// What a book's page has behind its content.
    static var pageColor: Color {
        #if os(iOS)
        Color(uiColor: .systemGroupedBackground)
        #else
        Color(nsColor: .textBackgroundColor)
        #endif
    }

    static func key(of book: BookId) -> CoverKey {
        CoverKey(book: book, kind: .bookHeader)
    }

    func cover(isPaused: Bool = false) -> some View {
        CoverView(
            cover: key,
            share: finale?.share ?? Double(state.readShare),
            playback: CoverPlayback(
                isFinalePlaying: finale?.isStarted == true,
                isFinaleVisible: state.isFinaleVisible
            ),
            isAnimated: isAnimated,
            isPaused: isPaused,
            onFinaleEnd: finale?.onEnd ?? {},
            onUnreadableChange: onUnreadableChange
        )
    }

    /// The cover as a card of its own, with its check.
    func card() -> some View {
        cover()
            .aspectRatio(BookCoverGeometry.cardRatio, contentMode: .fit)
            .overlay(alignment: .bottomTrailing) { check(size: 28, padding: 10) }
            .clipShape(RoundedRectangle(cornerRadius: BookCoverGeometry.cardCornerRadius, style: .continuous))
    }

    func check(size: CGFloat, padding: CGFloat) -> some View {
        ZStack {
            if state.isCheckVisible {
                CoverCheck(font: .system(size: size), padding: padding)
            }
        }
        .animation(.spring(duration: 0.4), value: state.isCheckVisible)
    }
}
