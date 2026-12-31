import SwiftUI

/// The page a cover folds over: its place, and the room of the bars over it.
struct BookCoverPage: Equatable {
    /// In the window. A list's rows have their own coordinate spaces on the Mac, and only the window's is the same to all.
    var left: CGFloat = 0
    var contentTop: CGFloat = 0
    var width: CGFloat = 0
    var top: CGFloat = 0

    init() {}

    init(_ proxy: GeometryProxy) {
        let frame = proxy.frame(in: .global)
        left = frame.minX
        contentTop = frame.minY
        width = proxy.size.width
        top = proxy.safeAreaInsets.top
    }
}

/// Where the card stands across a page, and the width that page had: a row scrolled away doesn't follow a resize.
struct BookCoverCardPlace: Equatable {
    let range: ClosedRange<CGFloat>
    /// Nil when it was measured before the page, or before the card had a width.
    let pageWidth: CGFloat?

    init(frame: CGRect, page: BookCoverPage) {
        range = (frame.minX - page.left) ... (frame.maxX - page.left)
        pageWidth = page.width > 0 && frame.width > 0 ? page.width : nil
    }
}

extension View {
    /// Follows the list's scroll for the cover over its top. `drawsBar` when the cover's header is the list's bar too.
    func foldsCover(_ scroll: BookCoverScroll, isEnabled: Bool, drawsBar: Bool) -> some View {
        modifier(FoldsCover(scroll: scroll, isEnabled: isEnabled, drawsBar: drawsBar))
    }

    func reportsScroll(to scroll: BookCoverScroll) -> some View {
        onScrollGeometryChange(for: CGFloat.self) { geometry in
            geometry.contentOffset.y + geometry.contentInsets.top
        } action: { _, scrolled in
            scroll.update(scrolled: scrolled)
        }
    }

    /// Reads how far under the page's top the list puts its first row, which this view starts.
    func measuresRowOffset(_ offset: Binding<CGFloat>, page: BookCoverPage, scroll: BookCoverScroll) -> some View {
        onGeometryChange(for: CGFloat?.self) { proxy in
            page.width > 0 ? proxy.frame(in: .global).minY - page.contentTop : nil
        } action: { measured in
            // Only at rest: the row and the scroll don't report the same frame.
            guard let measured, scroll.isAtRest else { return }
            offset.wrappedValue = max(measured.rounded(), 0)
        }
    }

    /// Tells the scroll when the list lets go of the row this view starts. Only on the Mac, whose covered pages keep their
    /// rows: on iOS a row also goes with its page, under the reader.
    func tellsWhenGone(_ scroll: BookCoverScroll) -> some View {
        #if os(macOS)
        onAppear { scroll.isRowGone = false }
            .onDisappear { scroll.isRowGone = true }
        #else
        self
        #endif
    }

    /// The list's row under the cover: it stands on the page, not on a card.
    func coverRow() -> some View {
        listRowInsets(EdgeInsets())
            .listRowBackground(Color.clear)
            .listRowSeparator(.hidden)
    }
}

private struct FoldsCover: ViewModifier {
    let scroll: BookCoverScroll
    let isEnabled: Bool
    let drawsBar: Bool

    func body(content: Content) -> some View {
        content
            // The cover starts at the very top, so the list's own margin over its first section goes.
            .contentMargins(.top, isEnabled ? 0 : nil, for: .scrollContent)
            .hidesTopScrollEdgeEffect(isEnabled && drawsBar)
            .reportsScroll(to: scroll)
    }
}
