import AppIntents

// This file belongs to BOTH the main app target AND the BibleDownloadWidget extension target, as
// DownloadActivityAttributes.swift does.

enum DownloadKind: String {
    case bible
    case episode
}

enum DownloadAction: String {
    case pause
    case resume
    case cancel
}

/// A button of a download's Live Activity. Being a `LiveActivityIntent`, the system performs it in the app's process,
/// which it wakes up in the background when needed, so a paused download resumes with the app closed.
struct DownloadActionIntent: LiveActivityIntent {
    static var title: LocalizedStringResource = "Download action"
    /// Only the buttons use it: it means nothing in the Shortcuts app.
    static var isDiscoverable = false

    /// Set by the app at launch; the widget extension, which only draws the buttons, leaves it nil.
    @MainActor static var perform: ((DownloadKind, DownloadAction, String) async -> Void)?

    @Parameter(title: "Kind")
    var kind: String

    @Parameter(title: "Action")
    var action: String

    @Parameter(title: "Download ID")
    var downloadId: String

    init() {}

    init(kind: DownloadKind, action: DownloadAction, downloadId: String) {
        self.kind = kind.rawValue
        self.action = action.rawValue
        self.downloadId = downloadId
    }

    func perform() async throws -> some IntentResult {
        if let kind = DownloadKind(rawValue: kind), let action = DownloadAction(rawValue: action) {
            await Self.perform?(kind, action, downloadId)
        }
        return .result()
    }
}
