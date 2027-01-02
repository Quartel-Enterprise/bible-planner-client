import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// The app's own notifications: SwiftUI's scenePhase doesn't change in a view that UIKit or AppKit presents.
enum AppActivity {
    #if os(iOS)
    static let didBecomeActive = UIApplication.didBecomeActiveNotification
    static let willResignActive = UIApplication.willResignActiveNotification
    #else
    static let didBecomeActive = NSApplication.didBecomeActiveNotification
    static let willResignActive = NSApplication.willResignActiveNotification
    #endif
}
