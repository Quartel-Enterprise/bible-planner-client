import FirebaseAppCheck
import OSLog
import WatchShared

/// The tokens of Firebase App Check, which the functions that answer only the genuine app ask for.
final class WatchAppCheckTokenProvider: App_checkAppCheckTokenProvider {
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
