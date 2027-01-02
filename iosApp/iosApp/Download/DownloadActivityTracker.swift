import ActivityKit
import Foundation

/// Starts, updates and ends the Live Activities of one kind of download, each found by the download's id.
final class DownloadActivityTracker<Attributes: DownloadActivityAttributes> {
    /// What a download is called in the in-app language, for the kinds whose attributes can't tell it.
    typealias NameLabel = (Attributes, NativeLocalization) -> String?

    /// What the app knows of a download's Live Activity.
    private struct Entry {
        let activity: Activity<Attributes>
        var progress: Double
        var isPaused: Bool
    }

    private let nameLabel: NameLabel
    private let lock = NSLock()
    private var entries: [String: Entry] = [:]
    /// Where this run of each download started, to estimate the time left.
    private var runStarts: [String: (time: Date, progress: Double)] = [:]
    /// The last change sent to each Live Activity, which the next one waits for, so they arrive in order.
    private var lastChanges: [String: Task<Void, Never>] = [:]
    private var languageTag = NativeLocalization.currentLanguageTag()
    private var languageObserver: NSObjectProtocol?

    init(nameLabel: @escaping NameLabel = { _, _ in nil }) {
        self.nameLabel = nameLabel
        adoptOrphanedActivities()
        languageObserver = NotificationCenter.default.addObserver(
            forName: UserDefaults.didChangeNotification,
            object: nil,
            queue: nil
        ) { [weak self] _ in self?.resendTextIfLanguageChanged() }
    }

    // MARK: - Lifecycle

    /// Starts the download's Live Activity on its first progress, then updates it. A paused one always switches back
    /// to downloading; otherwise changes below 1% are skipped.
    func show(_ attributes: Attributes, progress: Double) {
        guard ActivityAuthorizationInfo().areActivitiesEnabled else { return }
        let id = attributes.downloadId
        // Resolved before the lock: it reads the defaults and may look a bundle up.
        let text = DownloadActivityText.current()
        lock.lock()
        defer { lock.unlock() }
        let runStart = runStarts[id] ?? (time: Date(), progress: progress)
        runStarts[id] = runStart
        // One the person swiped away stays away until the download stops.
        if entries[id]?.activity.activityState == .dismissed { return }
        if let entry = entries[id], !entry.activity.isLive { entries.removeValue(forKey: id) }
        guard var entry = entries[id] else {
            // Still under the lock, so two progress updates can't each start an activity for the download.
            startLocked(attributes, progress: progress, text: text)
            return
        }
        guard entry.isPaused || abs(progress - entry.progress) >= 0.01 else { return }
        entry.isPaused = false
        entry.progress = progress
        entries[id] = entry
        let state = makeState(
            of: attributes,
            text: text,
            progress: progress,
            downloadState: .downloading,
            estimatedSecondsLeft: estimatedSecondsLeft(progress: progress, runStart: runStart)
        )
        sendLocked(id) { await entry.activity.update(.init(state: state, staleDate: nil)) }
    }

    /// Calls `completion` once the paused state reached the Live Activity, or right away without one.
    func pause(_ id: String, completion: @escaping () -> Void) {
        let text = DownloadActivityText.current()
        lock.lock()
        defer { lock.unlock() }
        runStarts.removeValue(forKey: id)
        guard var entry = entries[id], entry.activity.isLive else {
            entries.removeValue(forKey: id)
            completion()
            return
        }
        entry.isPaused = true
        entries[id] = entry
        dlog("pause — \(id) at \(Int(entry.progress * 100))%", tag: "LIVE_ACTIVITY")
        let state = makeState(
            of: entry.activity.attributes,
            text: text,
            progress: entry.progress,
            downloadState: .paused,
            estimatedSecondsLeft: nil
        )
        sendLocked(id) {
            await entry.activity.update(.init(state: state, staleDate: nil))
            completion()
        }
    }

    /// Shows how the download ended, then dismisses it after a few seconds, or minutes when it's kept.
    func finish(_ id: String, isSuccess: Bool, isKept: Bool, completion: @escaping () -> Void) {
        let text = DownloadActivityText.current()
        end(id, completion: completion) { [self] entry in
            let state = makeState(
                of: entry.activity.attributes,
                text: text,
                progress: isSuccess ? 1.0 : entry.progress,
                downloadState: isSuccess ? .complete : .failed,
                estimatedSecondsLeft: nil
            )
            return (.init(state: state, staleDate: nil), .after(.now + (isKept ? 600 : 5)))
        }
    }

    func dismiss(_ id: String, completion: @escaping () -> Void) {
        end(id, completion: completion) { _ in (nil, .immediate) }
    }

    func keepOnly(_ ids: [String]) {
        lock.lock()
        let leftover = Set(entries.keys).subtracting(ids)
        lock.unlock()
        leftover.forEach { dismiss($0) {} }
    }

    // MARK: - Helpers

    private func end(
        _ id: String,
        completion: @escaping () -> Void,
        with ending: (Entry) -> (ActivityContent<DownloadActivityState>?, ActivityUIDismissalPolicy)
    ) {
        lock.lock()
        defer { lock.unlock() }
        runStarts.removeValue(forKey: id)
        guard let entry = entries.removeValue(forKey: id) else {
            completion()
            return
        }
        let (content, dismissalPolicy) = ending(entry)
        dlog("end — \(id), \(content?.state.downloadState.rawValue ?? "dismissed")", tag: "LIVE_ACTIVITY")
        sendLocked(id) {
            await entry.activity.end(content, dismissalPolicy: dismissalPolicy)
            completion()
        }
    }

    /// Takes over the Live Activities still up from before the app was last terminated, so they can be updated or ended.
    private func adoptOrphanedActivities() {
        lock.lock()
        defer { lock.unlock() }
        for activity in Activity<Attributes>.activities where activity.isLive {
            let state = activity.content.state
            entries[activity.attributes.downloadId] = Entry(
                activity: activity,
                progress: state.progress,
                isPaused: state.downloadState == .paused
            )
        }
        dlog("adopted \(entries.count) \(Attributes.kind) activities", tag: "LIVE_ACTIVITY")
        // Their text is in the language of the launch that left them, or from a build that sent none.
        resendTextLocked()
    }

    /// Must be called with `lock` held.
    private func startLocked(_ attributes: Attributes, progress: Double, text: DownloadActivityText) {
        let id = attributes.downloadId
        // How the download ended before may still be on the Lock Screen.
        for ended in Activity<Attributes>.activities where ended.attributes.downloadId == id {
            sendLocked(id) { await ended.end(nil, dismissalPolicy: .immediate) }
        }
        let state = makeState(
            of: attributes,
            text: text,
            progress: progress,
            downloadState: .downloading,
            estimatedSecondsLeft: nil
        )
        do {
            let activity = try Activity.request(attributes: attributes, content: .init(state: state, staleDate: nil))
            entries[id] = Entry(activity: activity, progress: progress, isPaused: false)
            dlog("start — \(id) activityId: \(activity.id)", tag: "LIVE_ACTIVITY")
        } catch {
            // The app is in the background, or has as many as the system allows: the next progress tries again.
            dlog("start FAILED — \(error)", tag: "LIVE_ACTIVITY")
        }
    }

    /// Must be called with `lock` held.
    private func sendLocked(_ id: String, _ change: @escaping () async -> Void) {
        let previous = lastChanges[id]
        lastChanges[id] = Task {
            await previous?.value
            await change()
        }
    }

    private func estimatedSecondsLeft(progress: Double, runStart: (time: Date, progress: Double)) -> Double? {
        let done = progress - runStart.progress
        guard done > 0.01 else { return nil }
        let rate = done / Date().timeIntervalSince(runStart.time)
        guard rate > 0 else { return nil }
        return (1.0 - progress) / rate
    }

    /// The state with its text in the in-app language, which the widget extension has no way to read.
    private func makeState(
        of attributes: Attributes,
        text: DownloadActivityText,
        progress: Double,
        downloadState: DownloadActivityPhase,
        estimatedSecondsLeft: Double?
    ) -> DownloadActivityState {
        let percentLabel = text.percent(progress)
        return DownloadActivityState(
            progress: progress,
            progressStr: formatProgress(progress),
            downloadState: downloadState,
            estimatedTimeLabel: estimatedSecondsLeft.map(text.timeLeft),
            stateLabel: text.state(downloadState),
            progressLabel: text.progress(percentLabel),
            percentLabel: percentLabel,
            nameLabel: nameLabel(attributes, text.localization)
        )
    }

    /// The percentage as an older build of the widget shows it, with a dot.
    private func formatProgress(_ progress: Double) -> String {
        let rounded = Int((progress * 10000).rounded())
        let intPart = rounded / 100
        let fracPart = rounded % 100
        return fracPart == 0 ? "\(intPart)" : "\(intPart).\(String(format: "%02d", fracPart))"
    }

    /// Any defaults write posts the notification; only a new `AppleLanguages`, set by the app language screen, matters.
    private func resendTextIfLanguageChanged() {
        let currentTag = NativeLocalization.currentLanguageTag()
        lock.lock()
        defer { lock.unlock() }
        guard currentTag != languageTag else { return }
        languageTag = currentTag
        resendTextLocked()
    }

    /// Sends each Live Activity its current state again, with the text in the in-app language of now. Must be called
    /// with `lock` held.
    private func resendTextLocked() {
        let text = DownloadActivityText.current()
        for (id, entry) in entries where entry.activity.isLive {
            let state = makeState(
                of: entry.activity.attributes,
                text: text,
                progress: entry.progress,
                downloadState: entry.isPaused ? .paused : .downloading,
                estimatedSecondsLeft: nil
            )
            sendLocked(id) { await entry.activity.update(.init(state: state, staleDate: nil)) }
        }
    }
}

private extension Activity {
    /// Ended or dismissed activities stay listed for a while but ignore updates.
    var isLive: Bool { activityState == .active || activityState == .stale }
}
