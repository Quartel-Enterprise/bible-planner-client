import SwiftUI

/// Where two columns go on either side of the fold of an iPhone Duo held open on its side: the leading one ends where
/// the fold begins, and the gap between them is the fold's own room, so neither crosses it.
struct FoldColumns: Equatable {
    let leadingWidth: CGFloat
    let gap: CGFloat

    init?(fold: CGRect?) {
        guard let fold else { return nil }
        leadingWidth = fold.minX
        gap = fold.width
    }
}

extension View {
    /// Keeps `columns` on the two sides of the fold that runs down this view, nil where none does. The view must be
    /// the one that holds the columns, since the widths are measured from its leading edge.
    @ViewBuilder
    func readsFoldColumns(_ columns: Binding<FoldColumns?>) -> some View {
        #if os(iOS)
        background {
            ReadFoldReader(
                fold: Binding(
                    get: { nil },
                    set: { fold in
                        // The fold's frame also changes with the view's height, which the columns don't depend on.
                        let newColumns = FoldColumns(fold: fold)
                        if newColumns != columns.wrappedValue { columns.wrappedValue = newColumns }
                    }
                )
            )
        }
        #else
        self
        #endif
    }

    /// The leading one of two equal columns, which ends at the fold where there is one.
    func leadingColumn(_ columns: FoldColumns?) -> some View {
        frame(width: columns?.leadingWidth)
            .frame(maxWidth: columns == nil ? .infinity : nil)
    }
}
