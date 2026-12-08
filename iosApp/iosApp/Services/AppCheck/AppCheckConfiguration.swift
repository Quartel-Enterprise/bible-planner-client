import FirebaseAppCheck
import FirebaseCore

/// Firebase App Check proves to the episode function that a request comes from this app on a real device. The factory
/// is set before `FirebaseApp.configure()`, which reads it once. A Debug build isn't attested by Apple, so it uses the
/// debug provider, whose token (printed once in the console) is registered in the Firebase console.
enum AppCheckConfiguration {
    static func configure() {
        #if DEBUG
        AppCheck.setAppCheckProviderFactory(AppCheckDebugProviderFactory())
        #else
        AppCheck.setAppCheckProviderFactory(BiblePlannerAppCheckProviderFactory())
        #endif
    }

    /// Only episodes need a token, so it's fetched when one is asked for, not refreshed for every user from launch.
    /// Called after `FirebaseApp.configure()`, which creates the App Check instance.
    static func disableAutoRefresh() {
        AppCheck.appCheck().isTokenAutoRefreshEnabled = false
    }
}

/// DeviceCheck, which needs no entitlement. App Attest, the stronger check, needs the App Attest capability on the App
/// IDs and its entitlement in the app, which aren't set up yet; switch to `AppAttestProvider` where
/// `DCAppAttestService.shared.isSupported` once they are.
private final class BiblePlannerAppCheckProviderFactory: NSObject, AppCheckProviderFactory {
    func createProvider(with app: FirebaseApp) -> AppCheckProvider? {
        DeviceCheckProvider(app: app)
    }
}
