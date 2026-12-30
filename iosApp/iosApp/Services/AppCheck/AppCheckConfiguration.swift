import FirebaseAppCheck
import FirebaseCore

/// Firebase App Check proves to the edge functions that a request comes from this app on a real device. The factory
/// is set before `FirebaseApp.configure()`, which reads it once. A Debug build isn't attested by Apple, so it uses the
/// debug provider, whose token is registered in the Firebase console: the fixed one from `local.properties` when it is
/// set, else one made per install and printed once in the console.
enum AppCheckConfiguration {
    /// Only the first call in a process counts: Firebase raises an exception when it is configured twice.
    static func configureFirebase() {
        guard FirebaseApp.app() == nil else { return }
        configure()
        FirebaseApp.configure()
        disableAutoRefresh()
    }

    /// For the apps that also run without their `GoogleService-Info.plist`, which is gitignored: false when it isn't there.
    static func configureFirebaseIfRegistered() -> Bool {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return false }
        configureFirebase()
        return true
    }

    private static func configure() {
        #if DEBUG
        useFixedDebugToken()
        AppCheck.setAppCheckProviderFactory(AppCheckDebugProviderFactory())
        #else
        AppCheck.setAppCheckProviderFactory(BiblePlannerAppCheckProviderFactory())
        #endif
    }

    /// A token is fetched when a function call asks for one and then cached, not refreshed in the background.
    /// Called after `FirebaseApp.configure()`, which creates the App Check instance.
    private static func disableAutoRefresh() {
        AppCheck.appCheck().isTokenAutoRefreshEnabled = false
    }

    #if DEBUG
    /// The debug provider reads the token from the environment before making one of its own: AppCheckCore reads
    /// `AppCheckDebugToken`, the Firebase wrapper the documented `FIRAAppCheckDebugToken`, so both are set. A Debug
    /// build's scripts/add-app-check-debug-token.sh puts it in Info.plist; setting it here, and not in the scheme,
    /// reaches a launch from simctl or Finder too, so a new simulator needs no new registration.
    private static func useFixedDebugToken() {
        guard let token = Bundle.main.object(forInfoDictionaryKey: debugTokenKey) as? String, !token.isEmpty else {
            return
        }
        setenv(debugTokenKey, token, 1)
        setenv(firebaseDebugTokenEnvKey, token, 1)
    }

    private static let debugTokenKey = "AppCheckDebugToken"
    private static let firebaseDebugTokenEnvKey = "FIRAAppCheckDebugToken"
    #endif
}

/// DeviceCheck, which needs no entitlement. App Attest, the stronger check, needs the App Attest capability on the App
/// IDs and its entitlement in the app, which aren't set up yet; switch to `AppAttestProvider` where
/// `DCAppAttestService.shared.isSupported` once they are.
private final class BiblePlannerAppCheckProviderFactory: NSObject, AppCheckProviderFactory {
    func createProvider(with app: FirebaseApp) -> AppCheckProvider? {
        DeviceCheckProvider(app: app)
    }
}
