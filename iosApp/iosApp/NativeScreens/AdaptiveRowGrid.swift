import SwiftUI

/// A grid of equal columns, as many as fit at `minimumColumnWidth`, for a row of a `List` or a `Form`.
///
/// Why: a `LazyVGrid` there tells its row a height measured for an earlier width, then another one for the same width.
/// While an iPad window is resized the list measures that row again and again, and UIKit closes an app whose rows never
/// settle ("stuck in a recursive layout loop"). This one's height depends only on its width.
struct AdaptiveRowGrid: Layout {
    let minimumColumnWidth: CGFloat
    let spacing: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache _: inout ()) -> CGSize {
        let columns = columns(width: proposal.width)
        let heights = rowHeights(of: subviews, columns: columns)
        return CGSize(
            width: columns.totalWidth,
            height: heights.reduce(0, +) + spacing * CGFloat(max(heights.count - 1, 0))
        )
    }

    func placeSubviews(in bounds: CGRect, proposal _: ProposedViewSize, subviews: Subviews, cache _: inout ()) {
        let columns = columns(width: bounds.width)
        var top = bounds.minY
        for (row, height) in rowHeights(of: subviews, columns: columns).enumerated() {
            let first = row * columns.count
            for index in first ..< min(first + columns.count, subviews.count) {
                let left = bounds.minX + CGFloat(index - first) * (columns.width + spacing)
                subviews[index].place(
                    at: CGPoint(x: left + columns.width / 2, y: top + height / 2),
                    anchor: .center,
                    proposal: ProposedViewSize(width: columns.width, height: nil)
                )
            }
            top += height + spacing
        }
    }

    private struct Columns {
        let count: Int
        let width: CGFloat
        let totalWidth: CGFloat
    }

    private func columns(width: CGFloat?) -> Columns {
        // SwiftUI also asks with no width and with an infinite one, which no number of columns fills.
        guard let width, width.isFinite, width >= 0 else {
            return Columns(count: 1, width: minimumColumnWidth, totalWidth: minimumColumnWidth)
        }
        let count = max(Int((width + spacing) / (minimumColumnWidth + spacing)), 1)
        let columnWidth = (width - spacing * CGFloat(count - 1)) / CGFloat(count)
        return Columns(count: count, width: columnWidth, totalWidth: width)
    }

    private func rowHeights(of subviews: Subviews, columns: Columns) -> [CGFloat] {
        let proposal = ProposedViewSize(width: columns.width, height: nil)
        return stride(from: 0, to: subviews.count, by: columns.count).map { first in
            subviews[first ..< min(first + columns.count, subviews.count)]
                .map { $0.sizeThatFits(proposal).height }
                .max() ?? 0
        }
    }
}
