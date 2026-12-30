import SwiftUI

/// Both ends of a study's page.
private let studyHorizontalPadding: CGFloat = 16

/// A study's sections in the one readable column, or on an open iPhone Duo held on its side in two, one on either side
/// of its fold, so no text crosses it.
struct StudyColumns<Leading: View, Trailing: View>: View {
    let spacing: CGFloat
    /// The room the trailing sections open with under the others, which they don't need at the top of a column.
    var trailingTopInset: CGFloat = 0
    @ViewBuilder let leading: Leading
    @ViewBuilder let trailing: Trailing

    var body: some View {
        FoldColumnsReader { foldColumns in
            // Why: one layout that changes, not two, so a text left open stays open as the device folds.
            let layout = foldColumns.map { AnyLayout(HStackLayout(alignment: .top, spacing: $0.gap)) }
                ?? AnyLayout(VStackLayout(alignment: .leading, spacing: spacing))
            layout {
                VStack(alignment: .leading, spacing: spacing) { leading }
                    .leadingColumn(foldColumns)
                VStack(alignment: .leading, spacing: spacing) { trailing }
                    .padding(.top, foldColumns == nil ? 0 : -trailingTopInset)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            .frame(maxWidth: foldColumns == nil ? studyContentMaxWidth - 2 * studyHorizontalPadding : .infinity)
            .frame(maxWidth: .infinity)
        }
        .padding(.horizontal, studyHorizontalPadding)
    }
}

/// What a study shows in one piece (its tabs, its offer, its progress, its skeleton): centered, or on the leading side
/// of the fold of an open iPhone Duo held on its side.
struct StudyFoldSide<Content: View>: View {
    var maxWidth: CGFloat = .infinity
    @ViewBuilder let content: Content

    var body: some View {
        FoldColumnsReader { foldColumns in
            content
                .frame(maxWidth: foldColumns?.leadingWidth ?? maxWidth)
                .frame(maxWidth: .infinity, alignment: foldColumns == nil ? .center : .leading)
        }
    }
}
