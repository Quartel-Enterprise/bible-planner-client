import AppIntents
import Foundation

// MARK: - Live Activity Action Intents

struct PauseDownloadIntent: AppIntent {
    static let title: LocalizedStringResource = "Pause Download"
    static let openAppWhenRun: Bool = false

    @Parameter(title: "Version ID")
    var versionId: String

    func perform() async throws -> some IntentResult {
        postDarwinAction("pause", versionId: versionId)
        return .result()
    }
}

struct ResumeDownloadIntent: AppIntent {
    static let title: LocalizedStringResource = "Resume Download"
    static let openAppWhenRun: Bool = false

    @Parameter(title: "Version ID")
    var versionId: String

    func perform() async throws -> some IntentResult {
        postDarwinAction("resume", versionId: versionId)
        return .result()
    }
}

struct CancelDownloadIntent: AppIntent {
    static let title: LocalizedStringResource = "Cancel Download"
    static let openAppWhenRun: Bool = false

    @Parameter(title: "Version ID")
    var versionId: String

    func perform() async throws -> some IntentResult {
        postDarwinAction("cancel", versionId: versionId)
        return .result()
    }
}

private func postDarwinAction(_ action: String, versionId: String) {
    let name = "com.quare.bibleplanner.dl.\(action).\(versionId)" as CFString
    CFNotificationCenterPostNotification(
        CFNotificationCenterGetDarwinNotifyCenter(),
        CFNotificationName(name),
        nil, nil, true
    )
}
