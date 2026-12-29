import Foundation
import Shared
import SwiftUI

/*
 * Kotlin enums and sealed types reach Swift as classes, so these Swift enums mirror them to get exhaustive switches.
 */

enum ReportSourceKind: String {
    case chat = "CHAT"
    case dayStudy = "DAY_STUDY"
    case chapterStudy = "CHAPTER_STUDY"
}

enum ReportReasonKind: String {
    case offensive = "OFFENSIVE"
    case wrong = "WRONG"
    case other = "OTHER"
}

enum ReportFailureKind: Equatable {
    case noConnection
    case limitReached(dailyLimit: Int)
    case sessionEnded
    case unavailable

    init?(_ failure: (any AiContentReportFailure)?) {
        guard let failure else { return nil }
        if let limit = failure as? AiContentReportFailureLimitReached {
            self = .limitReached(dailyLimit: Int(limit.dailyLimit))
        } else if failure is AiContentReportFailureNoConnection {
            self = .noConnection
        } else if failure is AiContentReportFailureSessionEnded {
            self = .sessionEnded
        } else {
            self = .unavailable
        }
    }

    var systemImage: String {
        switch self {
        case .noConnection: "wifi.slash"
        case .limitReached, .unavailable: "exclamationmark.circle"
        case .sessionEnded: "person.crop.circle"
        }
    }
}

/// Maps the report of an AI text to words in the in-app language.
struct ReportText: Equatable, LocalizedStringTable {
    static let table = "Report"
    /// What the link to support opens is the ViewModel's to decide, so its address only marks the words as a link.
    private static let supportLink = URL(string: "bibleplanner-report:support")

    let localization: NativeLocalization

    /// Where the text is, such as "Assistant · Judges 4–5".
    func place(_ state: ReportAiContentUiState) -> String {
        [ReportSourceKind(rawValue: state.source.name).map(sourceName), state.reference]
            .compactMap(\.self)
            .joined(separator: " · ")
    }

    func reasonName(_ reason: AiContentReportReason) -> String {
        switch ReportReasonKind(rawValue: reason.name) {
        case .offensive: text("reason_offensive")
        case .wrong: text("reason_wrong")
        case .other, nil: text("reason_other")
        }
    }

    func failure(_ failure: ReportFailureKind) -> AttributedString {
        switch failure {
        case .noConnection: AttributedString(text("offline"))
        case .limitReached(let dailyLimit): limit(dailyLimit)
        case .sessionEnded: AttributedString(text("session_ended"))
        case .unavailable: AttributedString(text("unavailable"))
        }
    }

    private func sourceName(_ source: ReportSourceKind) -> String {
        switch source {
        case .chat: text("source_chat")
        case .dayStudy: text("source_day_study")
        case .chapterStudy: text("source_chapter_study")
        }
    }

    private func limit(_ dailyLimit: Int) -> AttributedString {
        var link = AttributedString(text("limit_support_link"))
        link.link = Self.supportLink
        link.underlineStyle = Text.LineStyle.single
        return AttributedString(format("limit", dailyLimit) + " ") + link + AttributedString(".")
    }
}
