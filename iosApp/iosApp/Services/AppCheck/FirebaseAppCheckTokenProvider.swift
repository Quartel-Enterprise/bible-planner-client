import FirebaseAppCheck
import Shared

/// The App Check token Kotlin sends with each edge function call. A token App Check can't give (no attestation on this
/// device, an app it doesn't recognize) is left out, and the call goes on without it.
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
