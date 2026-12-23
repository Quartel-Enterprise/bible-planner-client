import WatchConnectivity

/// Why the iPhone didn't answer, as far as the watch can tell the person what to do about it.
enum WatchIphoneReach {
    static var isAppMissing: Bool {
        !WCSession.default.isCompanionAppInstalled
    }

    /// The key of what makes it answer again. An iPhone that restarted stays out of reach until it is unlocked once.
    static var note: String? {
        WCSession.default.iOSDeviceNeedsUnlockAfterRebootForReachability ? "iphone_locked_note" : nil
    }
}
