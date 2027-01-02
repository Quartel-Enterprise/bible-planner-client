import Foundation
import Shared
#if os(iOS)
import UIKit
#endif

/// The texts about the connection: what failed, what to do and the page that explains it.
struct ConnectionText: Equatable, LocalizedStringTable {
    static let table = "Connection"

    let localization: NativeLocalization

    func title(_ cause: ConnectionFailureCause) -> String {
        withDevice("\(cause.textKey)_title")
    }

    /// Every other screen can say that reading goes on; a chapter that is missing can't.
    func message(_ cause: ConnectionFailureCause, isAboutChapter: Bool = false) -> String {
        if isAboutChapter, cause == .server {
            return text("server_chapter_message")
        }
        #if os(iOS)
        // iOS opens no settings but the app's own, so the text tells the way there.
        if cause == .offline || cause == .wrongClock {
            return text("\(cause.textKey)_message_ios")
        }
        #endif
        return text("\(cause.textKey)_message")
    }

    func notice(_ cause: ConnectionFailureCause) -> String {
        format(cause == .slowNetwork ? "notice_slow" : "notice_saved", title(cause), Self.deviceName)
    }

    /// A text that may name the device the person holds.
    func withDevice(_ key: String) -> String {
        format(key, Self.deviceName)
    }

    static var deviceName: String {
        #if os(iOS)
        UIDevice.current.userInterfaceIdiom == .pad ? "iPad" : "iPhone"
        #else
        "Mac"
        #endif
    }

    func lastAttempt(_ date: Date) -> String {
        format("last_attempt", date.formatted(Date.FormatStyle(time: .shortened).locale(localization.locale)))
    }
}

extension ConnectionFailureCause {
    fileprivate var textKey: String {
        name.lowercased()
    }

    /// Where the person fixes it and the button that goes there, or nil where the button tries again.
    var fix: (url: URL?, labelKey: String)? {
        switch self {
        case .captivePortal: (URL(string: "http://captive.apple.com"), "open_portal")
        #if os(macOS)
        case .offline: (URL(string: "x-apple.systempreferences:com.apple.wifi-settings-extension"), "open_wifi")
        case .wrongClock: (URL(string: "x-apple.systempreferences:com.apple.Date-Time-Settings.extension"), "open_clock")
        #endif
        default: nil
        }
    }
}
