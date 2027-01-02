import Observation
import Shared
import SwiftUI

/// Whether the chapter study sits beside the reader, where it drops its bar for a header of its own. The shared state
/// doesn't carry it, so the screen keeps it here.
@Observable
final class StudyPaneWidth {
    var isWide: Bool

    init(isWide: Bool) {
        self.isWide = isWide
    }
}
