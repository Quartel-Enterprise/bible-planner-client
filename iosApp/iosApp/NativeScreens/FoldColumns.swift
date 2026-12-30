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
