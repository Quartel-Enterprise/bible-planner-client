import SwiftUI

/// Tells a screen's ViewModel whether it is on screen, which the root's mini player steps aside for (a reader draws
/// its own, the episode player its controls): from when it appears until a page covers it (on the Mac the covered page
/// stays in the window, `PageCover`) or it leaves.
private struct ScreenShownReport: ViewModifier {
    let onChange: (Bool) -> Void
    @Environment(\.isPageCovered) private var isPageCovered
    @State private var isAppeared = false

    func body(content: Content) -> some View {
        content
            .onAppear { isAppeared = true }
            .onDisappear { isAppeared = false }
            .onChange(of: isAppeared && !isPageCovered) { _, isShown in
                onChange(isShown)
            }
    }
}

extension View {
    func reportsShown(_ onChange: @escaping (Bool) -> Void) -> some View {
        modifier(ScreenShownReport(onChange: onChange))
    }
}
