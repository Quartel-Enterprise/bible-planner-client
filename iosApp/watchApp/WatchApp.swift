import SwiftUI
import WatchShared

@main
struct WatchApp: App {
    @Environment(\.scenePhase) private var scenePhase

    init() {
        #if DEBUG
        if let run = WatchStoreScreenshotsRun.current {
            run.start()
            return
        }
        #endif
        WatchKoinKt.initializeKoinForWatch(firebaseServices: WatchFirebase.start())
        #if DEBUG
        // `-TestAccount free|pro` starts a Debug build signed in to that test account (docs/getting-started.md). A launch
        // without the argument only reads one default, and the shared code ignores a build without the developers' secret.
        if let accountName = UserDefaults.standard.string(forKey: "TestAccount") {
            WatchKoinKt.signInToTestAccountAtLaunch(accountName: accountName)
        }
        #endif
        WatchGlancePublisher.start()
    }

    var body: some Scene {
        WindowGroup {
            #if DEBUG
            if let run = WatchStoreScreenshotsRun.current {
                WatchStoreScreenshotsView(run: run)
            } else {
                WatchAccountView()
            }
            #else
            WatchAccountView()
            #endif
        }
        .onChange(of: scenePhase, initial: true) { _, phase in
            // A lowered wrist leaves the app inactive, still on screen, so only the background counts as leaving it.
            if phase == .background {
                try? WatchLifecycle.shared.onBackgrounded()
                WatchBackgroundSync.scheduleNext()
            } else {
                try? WatchLifecycle.shared.onForegrounded()
                if phase == .active { WatchGlancePublisher.redraw() }
            }
        }
        .backgroundTask(.appRefresh(WatchBackgroundSync.identifier)) {
            await WatchBackgroundSync.run()
        }
    }
}
