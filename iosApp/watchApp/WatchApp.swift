import SwiftUI
import WatchShared

@main
struct WatchApp: App {
    @Environment(\.scenePhase) private var scenePhase

    init() {
        WatchKoinKt.initializeKoinForWatch()
    }

    var body: some Scene {
        WindowGroup {
            WatchHomeView()
        }
        .onChange(of: scenePhase, initial: true) { _, phase in
            // A lowered wrist leaves the app inactive, still on screen, so only the background counts as leaving it.
            if phase == .background {
                try? WatchLifecycle.shared.onBackgrounded()
                WatchBackgroundSync.scheduleIfPending()
            } else {
                try? WatchLifecycle.shared.onForegrounded()
            }
        }
        .backgroundTask(.appRefresh(WatchBackgroundSync.identifier)) {
            await WatchBackgroundSync.run()
        }
    }
}
