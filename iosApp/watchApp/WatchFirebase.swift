import WatchShared

/// The watch has an app of its own in Firebase, by its bundle id. A build without the watch's `GoogleService-Info.plist`,
/// which is gitignored, sends no App Check token, no event and no error, instead of failing in `FirebaseApp.configure()`.
enum WatchFirebase {
    static func start() -> WatchFirebaseServices? {
        guard AppCheckConfiguration.configureFirebaseIfRegistered() else { return nil }
        return WatchFirebaseServices(
            appCheckTokenProvider: WatchAppCheckTokenProvider(),
            crashReporter: IosCrashReporter()
        )
    }
}
