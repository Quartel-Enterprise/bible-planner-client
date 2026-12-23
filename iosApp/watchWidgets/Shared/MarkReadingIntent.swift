import AppIntents
import os

/// Marks the reading drawn on the Smart Stack's widget.
///
/// It has to run in the app's process, which has the database and the sync. From watchOS 27 the intent asks for it. Before
/// that, the system runs one that may continue in the foreground there, and this one never asks to.
struct MarkReadingIntent: AppIntent {
    static let title: LocalizedStringResource = "Mark as read"
    static let isDiscoverable = false

    @available(watchOS 27.0, *)
    static var allowedExecutionTargets: ExecutionTargets { .main }

    /// Set by the app when it starts, which the system does in the background to run this.
    @MainActor static var markAsRead: ((WatchGlance.Reading) async -> Void)?

    @Parameter(title: "Week") var weekNumber: Int
    @Parameter(title: "Day") var dayNumber: Int
    @Parameter(title: "Plan") var planType: String

    init() {}

    init(reading: WatchGlance.Reading) {
        weekNumber = reading.weekNumber
        dayNumber = reading.dayNumber
        planType = reading.planType
    }

    @MainActor
    func perform() async throws -> some IntentResult {
        guard let markAsRead = Self.markAsRead else {
            // Not thrown: WidgetKit asks for errors to be handled here. The widget is drawn again, still unread.
            Logger().error("The reading wasn't marked: the system ran the widget's button outside the app")
            return .result()
        }
        await markAsRead(WatchGlance.Reading(weekNumber: weekNumber, dayNumber: dayNumber, planType: planType))
        return .result()
    }
}

@available(watchOSApplicationExtension, unavailable)
extension MarkReadingIntent: ForegroundContinuableIntent {}
