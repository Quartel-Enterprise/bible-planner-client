import Shared
import SwiftUI

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum DayTimingKind: String {
    case onTime = "ON_TIME"
    case overdue = "OVERDUE"
    case early = "EARLY"

    init(_ timing: DayTimingState) {
        self = DayTimingKind(rawValue: timing.name) ?? .onTime
    }
}

enum DayReadingCompleteMessageKind: String {
    case offline = "OFFLINE"
    case neverShowConfirmation = "NEVER_SHOW_CONFIRMATION"

    init?(_ message: DayReadingCompleteMessage) {
        self.init(rawValue: message.name)
    }
}
