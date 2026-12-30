import SwiftUI

/// Where two columns go on either side of the fold of an iPhone Duo held open on its side: the leading one ends where
/// the fold begins, and the gap between them is the fold's own room, so neither crosses it.
struct FoldColumns: Equatable {
    let leadingWidth: CGFloat
    let gap: CGFloat

    /// `minGap` is the least room between the columns, for a fold that takes less: by default the room between two cards.
    /// `mirroredWidth` is the width of a view laid out from right to left, whose leading column is on the right.
    init?(fold: CGRect?, minGap: CGFloat = 16, mirroredWidth: CGFloat? = nil) {
        guard let fold else { return nil }
        let center = mirroredWidth.map { $0 - fold.midX } ?? fold.midX
        gap = max(fold.width, minGap)
        leadingWidth = max((center - gap / 2).rounded(), 0)
    }
}

/// Draws two columns with the two sides of the fold that runs down them, nil where none does. It wraps the view that
/// holds the columns, since the widths are measured from its leading edge.
///
/// Why: a view of its own, so the columns it read leave with it. Kept by a screen that swaps the columns for one list as
/// the device closes, they would still be there when two columns come back on a screen with no fold.
struct FoldColumnsReader<Content: View>: View {
    @ViewBuilder let content: (FoldColumns?) -> Content
    @State private var columns: FoldColumns?

    var body: some View {
        content(columns)
            #if os(iOS)
            .background { ReadFoldReader(fold: foldBinding) }
            #endif
    }

    #if os(iOS)
    private var foldBinding: Binding<CGRect?> {
        Binding(
            get: { nil },
            set: { fold in
                // The fold's frame also changes with the view's height, which the columns don't depend on.
                let newColumns = FoldColumns(fold: fold)
                if newColumns != columns { columns = newColumns }
            }
        )
    }
    #endif
}

extension View {
    /// The leading one of two equal columns, which ends at the fold where there is one.
    func leadingColumn(_ columns: FoldColumns?) -> some View {
        frame(width: columns?.leadingWidth)
            .frame(maxWidth: columns == nil ? .infinity : nil)
    }
}

/// The side of the fold a screen's title goes to.
enum FoldTitleSide {
    case leading
    case trailing
}

extension View {
    /// Keeps `offset` on how far a bar's centered title moves to stand in the middle of one side of an iPhone Duo's
    /// fold, which would run through it; zero where no fold runs down the screen. Set on the screen, not on the title.
    func readsFoldTitleOffset(_ offset: Binding<CGFloat>, side: FoldTitleSide) -> some View {
        background {
            GeometryReader { proxy in
                FoldColumnsReader { columns in
                    Color.clear
                        .onChange(of: columns?.titleOffset(side: side, width: proxy.size.width) ?? 0, initial: true) {
                            offset.wrappedValue = $1
                        }
                }
            }
        }
    }
}

private extension FoldColumns {
    func titleOffset(side: FoldTitleSide, width: CGFloat) -> CGFloat {
        switch side {
        case .leading: (leadingWidth - width) / 2
        case .trailing: (leadingWidth + gap) / 2
        }
    }
}
