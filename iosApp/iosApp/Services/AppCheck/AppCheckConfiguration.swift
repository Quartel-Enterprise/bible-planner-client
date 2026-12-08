import DeviceCheck
import FirebaseAppCheck
import FirebaseCore

/// Firebase App Check proves to the episode function that a request comes from this app on a real device. It is set
/// before `FirebaseApp.configure()`, which reads the factory once. A Debug build isn't attested by Apple, so it uses the
/// debug provider, whose token (printed once in the console) is registered in the Firebase console.
enum AppCheckConfiguration {
    static func configure() {
        #if DEBUG
        AppCheck.setAppCheckProviderFactory(AppCheckDebugProviderFactory())
        #else
        AppCheck.setAppCheckProviderFactory(BiblePlannerAppCheckProviderFactory())
        #endif
    }
}

/// App Attest where the device supports it; DeviceCheck elsewhere, as on a Mac where App Attest isn't available.
private final class BiblePlannerAppCheckProviderFactory: NSObject, AppCheckProviderFactory {
    func createProvider(with app: FirebaseApp) -> AppCheckProvider? {
        if DCAppAttestService.shared.isSupported {
            return AppAttestProvider(app: app)
        }
        return DeviceCheckProvider(app: app)
    }
}
