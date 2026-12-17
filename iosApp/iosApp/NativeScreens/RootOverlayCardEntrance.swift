import SwiftUI

/// A card the root hosts over its pages, as tall as it reports: it measures the card, slides it up once it shows, and
/// slides it away before the root drops its view, which `reportHeight(0)` tells it to.
struct RootOverlayCard<Card: View>: View {
    /// How far below its place the card starts, past the spacing the root leaves under it.
    private let enterDistanceExtra: CGFloat = 32

    let isVisible: Bool
    /// Read again once the card has slid away: a card shown again meanwhile stays.
    let isStillVisible: () -> Bool
    let reportHeight: (CGFloat) -> Void
    /// Runs each time the card comes back.
    var onShow: () -> Void = {}
    /// Asked as the card shows: true when something already flew to its place (the watch page's minimize), so it shows
    /// there at once rather than slide up again.
    var isEntranceSkipped: () -> Bool = { false }
    @ViewBuilder let card: () -> Card

    @State private var cardHeight: CGFloat = 0
    @State private var isEntered = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(spacing: 0) {
            card()
                .fixedSize(horizontal: false, vertical: true)
                .onGeometryChange(for: CGFloat.self) { geometry in
                    geometry.size.height
                } action: { height in
                    cardHeight = height
                }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .offset(y: isEntered || reduceMotion ? 0 : cardHeight + enterDistanceExtra)
        .opacity(isEntered ? 1 : 0)
        .ignoresSafeArea()
        .onChange(of: isVisible ? cardHeight : 0, initial: true) { _, height in
            guard height > 0 else { return }
            reportHeight(height)
            guard !isEntered else { return }
            if isEntranceSkipped() {
                var transaction = Transaction()
                transaction.disablesAnimations = true
                withTransaction(transaction) {
                    isEntered = true
                }
                return
            }
            withAnimation(.snappy) {
                isEntered = true
            }
        }
        .onChange(of: isVisible) { _, isVisible in
            if isVisible {
                onShow()
            } else {
                leave()
            }
        }
    }

    private func leave() {
        guard isEntered else {
            reportHeight(0)
            return
        }
        withAnimation(.easeIn(duration: 0.2)) {
            isEntered = false
        } completion: {
            if !isStillVisible() {
                reportHeight(0)
            }
        }
    }
}
