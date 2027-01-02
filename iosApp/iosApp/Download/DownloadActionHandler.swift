import Shared

/// Hands the buttons of the downloads' Live Activities to the shared code.
enum DownloadActionHandler {
    @MainActor static func install() {
        DownloadActionIntent.perform = { kind, action, downloadId in
            dlog("\(action) \(kind) \(downloadId)", tag: "LIVE_ACTIVITY")
            try? await handle(kind: kind, action: action, downloadId: downloadId)
        }
    }

    @MainActor private static func handle(kind: DownloadKind, action: DownloadAction, downloadId: String) async throws {
        let actions = DownloadActions.shared
        switch (kind, action) {
        case (.bible, .pause): try await actions.pauseBibleVersion(versionId: downloadId)
        case (.bible, .resume): try await actions.resumeBibleVersion(versionId: downloadId)
        case (.bible, .cancel): try await actions.cancelBibleVersion(versionId: downloadId)
        // An episode's download has no pause of its own, so its Live Activity shows no such button.
        case (.episode, .pause): break
        case (.episode, .resume): try await actions.resumeEpisode(downloadId: downloadId)
        case (.episode, .cancel): try await actions.cancelEpisode(downloadId: downloadId)
        }
    }
}
