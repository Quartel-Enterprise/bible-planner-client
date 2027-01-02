import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// The root's snackbar: shows the messages every screen sends to `AppSnackbarController` one at a time, each for a few
/// seconds, as the Compose root's `SnackbarHost` does. Between messages it shows the first sync's status
/// (`SyncStatusViewModel`) while there is one, a message covering it for a moment as it does on Android. It tells the
/// root whether its view is hosted and how tall it is, so the root gives the view only that room and the screens below
/// keep their taps.
@Observable
final class NativeRootSnackbarModel {
    struct Shown: Equatable {
        let id: Int
        let text: String
        let isDismissible: Bool
    }

    /// The first sync after a sign-in, as `SyncStatusPhase` names it while it shows.
    enum SyncStatus: Equatable {
        case bringingData
        case allSet
        case failed
        /// Not of the sync: the connection's trouble, told in the same room with a way to the page about it.
        case connection(ConnectionFailureCause)
        /// The session ended without the person asking, with a way to log in again.
        case sessionLost
    }

    /// Material's short duration, which the Compose root uses for every message.
    private static let duration: Duration = .seconds(4)
    /// Longer with VoiceOver, which reads the message aloud first.
    private static let voiceOverDuration: Duration = .seconds(10)
    /// How long the bar takes to slide away before the next message or before the root drops its view.
    private static let exitDuration: Duration = .milliseconds(350)

    private(set) var shown: Shown?
    private(set) var syncStatus: SyncStatus?

    /// Whether the root hosts the view: while a message or the sync status shows and while it slides away.
    var isHosted: Bool {
        isShowingMessages || isSyncStatusHosted
    }

    /// True from a message's arrival until the last one has slid away, so the sync status waits for its room.
    private(set) var isShowingMessages = false
    @ObservationIgnored private var isSyncStatusHosted = false
    @ObservationIgnored private var syncStatusExit: Task<Void, Never>?
    /// The bar's height in points, kept while it slides away.
    @ObservationIgnored private(set) var height: CGFloat = 0
    /// Runs the button of a status that has one: the page about the connection, or the login.
    @ObservationIgnored var onStatusAction: ((SyncStatus) -> Void)?
    /// Runs when `isHosted` or `height` changes, so the root lays the view out again.
    @ObservationIgnored var onLayoutChange: (() -> Void)?

    @ObservationIgnored private var queue: [NativeSnackbarMessage] = []
    @ObservationIgnored private var nextId = 0
    @ObservationIgnored private var timer: Task<Void, Never>?

    func enqueue(_ message: NativeSnackbarMessage) {
        queue.append(message)
        if !isShowingMessages {
            showNext()
        }
    }

    /// The sync status to show between messages, or nil once it is over; the view announces each new one.
    func setSyncStatus(_ status: SyncStatus?) {
        guard status != syncStatus else { return }
        syncStatusExit?.cancel()
        syncStatus = status
        if status != nil {
            isSyncStatusHosted = true
            onLayoutChange?()
            return
        }
        syncStatusExit = Task { @MainActor [weak self] in
            try? await Task.sleep(for: Self.exitDuration)
            guard !Task.isCancelled, let self else { return }
            isSyncStatusHosted = false
            releaseRoomIfIdle()
        }
    }

    func reportHeight(_ height: CGFloat) {
        guard height > 0, height != self.height else { return }
        self.height = height
        onLayoutChange?()
    }

    /// The close button or a swipe down: the bar leaves at once and the next message follows.
    func dismiss() {
        guard shown != nil else { return }
        timer?.cancel()
        hideCurrent()
    }

    func clear() {
        timer?.cancel()
        timer = nil
        syncStatusExit?.cancel()
        syncStatusExit = nil
        queue = []
    }

    private func releaseRoomIfIdle() {
        if !isHosted {
            height = 0
        }
        onLayoutChange?()
    }

    private func showNext() {
        guard !queue.isEmpty else {
            isShowingMessages = false
            releaseRoomIfIdle()
            return
        }
        let message = queue.removeFirst()
        nextId += 1
        isShowingMessages = true
        onLayoutChange?()
        shown = Shown(id: nextId, text: message.text, isDismissible: message.isDismissible)
        AccessibilityNotification.Announcement(message.text).post()
        #if os(iOS)
        let isVoiceOverRunning = UIAccessibility.isVoiceOverRunning
        #else
        let isVoiceOverRunning = NSWorkspace.shared.isVoiceOverEnabled
        #endif
        let duration = isVoiceOverRunning ? Self.voiceOverDuration : Self.duration
        timer = Task { @MainActor [weak self] in
            try? await Task.sleep(for: duration)
            guard !Task.isCancelled else { return }
            self?.hideCurrent()
        }
    }

    private func hideCurrent() {
        shown = nil
        timer = Task { @MainActor [weak self] in
            try? await Task.sleep(for: Self.exitDuration)
            guard !Task.isCancelled else { return }
            self?.showNext()
        }
    }
}

/// Draws the root's snackbar at the bottom of the room the root gives it: a short message on a material bar, with a
/// close button for the messages that offer one, which a swipe down dismisses too.
struct NativeRootSnackbarView: View {
    let model: NativeRootSnackbarModel
    @State private var localization = NativeLocalization.current()
    @State private var announcedSyncStatus: NativeRootSnackbarModel.SyncStatus?

    var body: some View {
        let strings = NativeRootText(localization: localization)
        VStack(spacing: 0) {
            if let shown = model.shown {
                SnackbarBar(shown: shown, strings: strings, onDismiss: model.dismiss)
                    .fixedSize(horizontal: false, vertical: true)
                    .onGeometryChange(for: CGFloat.self) { proxy in
                        proxy.size.height
                    } action: { height in
                        model.reportHeight(height)
                    }
                    .id(shown.id)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            } else if !model.isShowingMessages, let status = model.syncStatus {
                SyncStatusBar(status: status, strings: strings, onAction: { model.onStatusAction?(status) })
                    .fixedSize(horizontal: false, vertical: true)
                    .onGeometryChange(for: CGFloat.self) { proxy in
                        proxy.size.height
                    } action: { height in
                        model.reportHeight(height)
                    }
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
        .animation(.snappy, value: model.shown)
        .animation(.snappy, value: model.syncStatus)
        .ignoresSafeArea()
        .followingAppLanguage($localization)
        .onChange(of: model.syncStatus) { announceSyncStatus(strings: strings) }
        .onChange(of: model.isShowingMessages) { announceSyncStatus(strings: strings) }
    }

    /// Announces the sync status only while its bar is on screen, and a status only once: a message covering it and
    /// going away doesn't make VoiceOver say it again.
    private func announceSyncStatus(strings: NativeRootText) {
        guard !model.isShowingMessages, let status = model.syncStatus else {
            if model.syncStatus == nil {
                announcedSyncStatus = nil
            }
            return
        }
        guard status != announcedSyncStatus else { return }
        announcedSyncStatus = status
        AccessibilityNotification.Announcement(SyncStatusBar.text(of: status, strings: strings)).post()
    }
}

/// The first sync's status on the snackbar's bar: a spinner while the account's data comes in, a check once it is all
/// here, a note when it couldn't come yet. No button: it goes away by itself.
private struct SyncStatusBar: View {
    let status: NativeRootSnackbarModel.SyncStatus
    let strings: NativeRootText
    let onAction: () -> Void

    private var actionTitle: String? {
        let connection = ConnectionText(localization: strings.localization)
        return switch status {
        case .connection: connection.text("notice_understand")
        case .sessionLost: connection.text("session_lost_login")
        default: nil
        }
    }

    static func text(of status: NativeRootSnackbarModel.SyncStatus, strings: NativeRootText) -> String {
        switch status {
        case .bringingData: strings.text("sync_status_bringing_data")
        case .allSet: strings.text("sync_status_all_set")
        case .failed: strings.text("sync_status_failed")
        case let .connection(cause):
            ConnectionText(localization: strings.localization).notice(cause)
        case .sessionLost:
            ConnectionText(localization: strings.localization).withDevice("session_lost")
        }
    }

    var body: some View {
        HStack(spacing: 10) {
            icon
                .frame(width: 20, height: 20)
            Text(Self.text(of: status, strings: strings))
                .font(.subheadline)
                .foregroundStyle(.primary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentTransition(.opacity)
            if let actionTitle {
                Button(actionTitle, action: onAction)
                    .font(.subheadline.weight(.semibold))
                    .buttonStyle(.borderless)
            }
        }
        .padding(.vertical, 14)
        .padding(.horizontal, 16)
        .floatingBarBackground(cornerRadius: 14)
        .accessibilityElement(children: actionTitle == nil ? .combine : .contain)
        // The sync's has no button: taps go to what lies under it.
        .allowsHitTesting(actionTitle != nil)
    }

    @ViewBuilder
    private var icon: some View {
        switch status {
        case .bringingData:
            ProgressView()
                .controlSize(.small)
        case .allSet:
            Image(systemName: "checkmark.circle.fill")
                .foregroundStyle(.tint)
                .accessibilityHidden(true)
        case .failed, .connection:
            Image(systemName: "exclamationmark.icloud")
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
        case .sessionLost:
            Image(systemName: "person.crop.circle.badge.exclamationmark")
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
        }
    }
}

private struct SnackbarBar: View {
    let shown: NativeRootSnackbarModel.Shown
    let strings: NativeRootText
    let onDismiss: () -> Void

    var body: some View {
        HStack(spacing: 4) {
            Text(shown.text)
                .font(.subheadline)
                .foregroundStyle(.primary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, 14)
            if shown.isDismissible {
                FloatingBarCloseButton(label: strings.text("snackbar_dismiss"), action: onDismiss)
            }
        }
        .padding(.leading, 16)
        .padding(.trailing, shown.isDismissible ? 4 : 16)
        .floatingBarBackground(cornerRadius: 14)
        .gesture(
            DragGesture(minimumDistance: 12).onEnded { value in
                // Only a message that offers its close button can be swiped away, as in the Compose root.
                if shown.isDismissible, value.translation.height > 20 {
                    onDismiss()
                }
            }
        )
        .accessibilityElement(children: .contain)
    }
}
