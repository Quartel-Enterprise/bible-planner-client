import SwiftUI
import WatchShared

@main
struct WatchApp: App {
    init() {
        WatchKoinKt.initializeKoinForWatch()
    }

    var body: some Scene {
        WindowGroup {
            WatchRootView()
        }
    }
}
