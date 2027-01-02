import SwiftUI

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
