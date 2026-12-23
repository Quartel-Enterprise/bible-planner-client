import FirebaseAppCheck
import FirebaseCore
import WatchShared

/// Firebase App Check for the watch, which has an app of its own in Firebase, by its bundle id. A build without the
/// watch's `GoogleService-Info.plist`, which is gitignored, sends no token, and the functions that need one refuse it.
enum WatchAppCheck {
    static func start() -> (any App_checkAppCheckTokenProvider)? {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return nil }
        AppCheckConfiguration.configure()
        FirebaseApp.configure()
        AppCheckConfiguration.disableAutoRefresh()
        return WatchAppCheckTokenProvider()
    }
}

private final class WatchAppCheckTokenProvider: App_checkAppCheckTokenProvider {
    func getToken() async throws -> String? {
        try? await AppCheck.appCheck().token(forcingRefresh: false).token
    }
}
