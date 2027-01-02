#if os(iOS)
import SwiftUI

extension View {
    /// Tells a `contentSheet` how tall the content of this scroll view is, with its bar, so the sheet rests at it.
    func reportsSheetContentHeight(to presentation: NativePresentation) -> some View {
        scrollBounceBehavior(.basedOnSize)
            .onScrollGeometryChange(for: CGFloat.self) { geometry in
                (geometry.contentSize.height + geometry.contentInsets.top).rounded(.up)
            } action: { _, height in
                presentation.contentHeight = height
            }
    }
}
#endif
