import Shared
import SwiftUI

extension View {
    /// Tries again by itself once what failed works, so nobody has to leave the screen and come back. A nil cause tries
    /// nothing, and a costly retry (an AI request) waits until the connection was seen to fail and come back.
    func retryingWhenFixed(_ cause: ConnectionFailureCause?, isCostly: Bool, onRetry: @escaping () -> Void) -> some View {
        modifier(RetryWhenFixedModifier(cause: cause, isCostly: isCostly, onRetry: onRetry))
    }
}

private struct RetryWhenFixedModifier: ViewModifier {
    let cause: ConnectionFailureCause?
    let isCostly: Bool
    let onRetry: () -> Void
    @State private var watch: (any Watch)?

    func body(content: Content) -> some View {
        content
            .onAppear {
                guard let cause else { return }
                watch?.cancel()
                watch = NativeConnection.shared.createFixedWatcher(cause: cause, isRetryCostly: isCostly)
                    .observe { _ in onRetry() }
            }
            .onDisappear {
                watch?.cancel()
                watch = nil
            }
            .onReceive(NotificationCenter.default.publisher(for: AppActivity.didBecomeActive)) { _ in
                // A clock set right shows at once when the person is back from the settings.
                if cause == .wrongClock { onRetry() }
            }
    }
}
