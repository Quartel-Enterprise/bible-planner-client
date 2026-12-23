import WatchConnectivity

/// Why the iPhone didn't answer, as far as the watch can tell the person what to do about it.
enum WatchIphoneReach {
    /// The session only knows it once it finished starting: before that every iPhone reads as one without the app.
    static var isAppMissing: Bool {
        WCSession.default.activationState == .activated && !WCSession.default.isCompanionAppInstalled
    }

    /// The iPhone is near, so what failed was its answer.
    static var isNear: Bool {
        WCSession.default.isReachable
    }

    /// The key of what makes it answer again. An iPhone that restarted stays out of reach until it is unlocked once.
    static var note: String? {
        WCSession.default.iOSDeviceNeedsUnlockAfterRebootForReachability ? "iphone_locked_note" : nil
    }
}
