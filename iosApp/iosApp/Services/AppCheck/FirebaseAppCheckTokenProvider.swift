import FirebaseAppCheck
import Shared

/// The App Check token Kotlin sends with each episode request. A token App Check can't give (no App Attest on this
/// device, an app it doesn't recognize) is left out, and the function then refuses the request.
final class FirebaseAppCheckTokenProvider: AppCheckTokenProvider {
    func getToken() async throws -> String? {
        do {
            return try await AppCheck.appCheck().token(forcingRefresh: false).token
        } catch {
            dlog("No App Check token: \(error.localizedDescription)", tag: "APP_CHECK")
            return nil
        }
    }
}
