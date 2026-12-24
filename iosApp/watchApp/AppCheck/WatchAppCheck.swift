import FirebaseAppCheck
import OSLog
import WatchShared

/// Firebase App Check for the watch, which has an app of its own in Firebase, by its bundle id. A build without the
/// watch's `GoogleService-Info.plist`, which is gitignored, sends no token, and the functions that need one refuse it.
enum WatchAppCheck {
    static func start() -> (any App_checkAppCheckTokenProvider)? {
        AppCheckConfiguration.configureFirebaseIfRegistered() ? WatchAppCheckTokenProvider() : nil
    }
}

private final class WatchAppCheckTokenProvider: App_checkAppCheckTokenProvider {
    private let logger = Logger(subsystem: Bundle.main.bundleIdentifier ?? "watchApp", category: "AppCheck")

    func getToken() async throws -> String? {
        do {
            return try await AppCheck.appCheck().token(forcingRefresh: false).token
        } catch {
            logger.error("No App Check token: \(error.localizedDescription, privacy: .public)")
            return nil
        }
    }
}
