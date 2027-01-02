import Shared
import SwiftUI

extension View {
    /// Tries again by itself once what failed works, so nobody has to leave the screen and come back. A nil cause tries
    /// nothing, and a costly retry (an AI request) waits until the connection was seen to fail and come back.
    func retryingWhenFixed(_ cause: ConnectionFailureCause?, isCostly: Bool, onRetry: @escaping () -> Void) -> some View {
        // The task runs only while the view shows, and starts over with another cause.
        task(id: cause?.name) {
            guard let cause else { return }
            let watch = NativeConnection.shared.createFixedWatcher(cause: cause, isRetryCostly: isCostly)
                .observe { _ in onRetry() }
            defer { watch.cancel() }
            await returnsToTheApp {
                // What was fixed in the settings or in the network's sign-in page shows once the person is back.
                if cause == .wrongClock || cause == .captivePortal { onRetry() }
            }
        }
    }

    /// Tells the root that a screen tells the failure itself, for as long as it shows.
    func countingAsConnectionFailure(_ isFailure: Bool = true) -> some View {
        task(id: isFailure) {
            guard isFailure else { return }
            ConnectionFailurePresence.shared.appear()
            defer { ConnectionFailurePresence.shared.disappear() }
            await returnsToTheApp {}
        }
    }
}

/// Runs `onReturn` each time the app is active again, until the task that called it is cancelled.
private func returnsToTheApp(_ onReturn: () -> Void) async {
    for await _ in NotificationCenter.default.notifications(named: AppActivity.didBecomeActive).map({ _ in }) {
        onReturn()
    }
}
