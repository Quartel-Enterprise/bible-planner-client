import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Tells a screen's ViewModel whether the app can be seen: the background on iOS (the screen locked or another app in
/// front) and, on the Mac, every window hidden, minimized or covered. Audio plays on there, but no frame is drawn.
private struct AppVisibleReport: ViewModifier {
    let onChange: (Bool) -> Void

    func body(content: Content) -> some View {
        #if os(iOS)
        let center = NotificationCenter.default
        content
            // Why: a change made while the screen was away, or before it was built, sends it no notification.
            .onAppear { onChange(UIApplication.shared.applicationState != .background) }
            .onReceive(center.publisher(for: UIApplication.didEnterBackgroundNotification)) { _ in
                onChange(false)
            }
            .onReceive(center.publisher(for: UIApplication.willEnterForegroundNotification)) { _ in
                onChange(true)
            }
        #else
        // Why: a Mac window behind another app's still shows, so only the occlusion state says it can't be seen.
        let occlusion = NotificationCenter.default.publisher(for: NSApplication.didChangeOcclusionStateNotification)
        content
            // Why: a change made while the screen was away, or before it was built, sends it no notification.
            .onAppear { onChange(NSApplication.shared.occlusionState.contains(.visible)) }
            .onReceive(occlusion) { _ in
                onChange(NSApplication.shared.occlusionState.contains(.visible))
            }
        #endif
    }
}

extension View {
    func reportsAppVisible(_ onChange: @escaping (Bool) -> Void) -> some View {
        modifier(AppVisibleReport(onChange: onChange))
    }
}
