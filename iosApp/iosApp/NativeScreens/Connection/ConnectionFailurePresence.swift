import Observation

/// How many screens tell a connection failure now, so the root's notice doesn't repeat what one already says.
@Observable
final class ConnectionFailurePresence {
    static let shared = ConnectionFailurePresence()

    private var count = 0

    var isShown: Bool {
        count > 0
    }

    func appear() {
        count += 1
    }

    func disappear() {
        count = max(0, count - 1)
    }
}
