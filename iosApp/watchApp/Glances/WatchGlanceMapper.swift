import WatchShared

extension WatchGlance {
    init(_ glanceDay: WatchGlanceDay) {
        let date = glanceDay.date.description
        let progress = glanceDay.planProgress
        let today = (glanceDay.uiState as? WatchGlanceUiStateConnected)?.today
        switch today {
        case let state as WatchTodayUiStateReading: self = .reading(state, date: date, progress: progress)
        case let state as WatchTodayUiStateUpToDate: self = .upToDate(state, date: date, progress: progress)
        case let state as WatchTodayUiStatePlanDone: self = .planDone(state, date: date, progress: progress)
        default: self = .notConnected(date: date)
        }
    }

    private static func reading(_ state: WatchTodayUiStateReading, date: String, progress: Double) -> WatchGlance {
        let isLate = state.mode == .behind
        let passages = WatchScreens.shared.getReadingLabel(passages: state.passages)
        let dayOfTotal = WatchText.text("day_of_total", Int(state.dayIndex), Int(state.totalDays))
        return WatchGlance(
            date: date,
            isConnected: true,
            kicker: WatchText.kicker(of: state.mode),
            headline: passages,
            detail: isLate ? WatchText.text("day_title", Int(state.dayIndex)) : dayOfTotal,
            badge: isLate ? WatchText.text("overdue") : nil,
            streakDays: streakDays(of: state.streakDays),
            streakLabel: streakLabel(of: state.streakDays),
            faceTitle: passages,
            faceDetail: dayOfTotal,
            dayText: String(state.dayIndex),
            planProgress: progress,
            reading: Reading(
                weekNumber: Int(state.day.weekNumber),
                dayNumber: Int(state.day.dayNumber),
                planType: state.day.readingPlanType.name
            ),
            markAsReadLabel: WatchText.text("mark_as_read")
        )
    }

    private static func upToDate(_ state: WatchTodayUiStateUpToDate, date: String, progress: Double) -> WatchGlance {
        let isCaughtUp = state.mode == .caughtup
        let nextDay = WatchText.text(isCaughtUp ? "tomorrow_day" : "next_day", Int(state.nextDayIndex))
        return WatchGlance(
            date: date,
            isConnected: true,
            kicker: WatchText.kicker(of: state.mode),
            headline: nextDay,
            detail: WatchScreens.shared.getReadingLabel(passages: state.nextPassages),
            badge: nil,
            streakDays: streakDays(of: state.streakDays),
            streakLabel: streakLabel(of: state.streakDays),
            faceTitle: WatchText.text(isCaughtUp ? "face_caught_up" : "face_ahead"),
            faceDetail: nextDay,
            dayText: nil,
            planProgress: progress,
            reading: nil,
            markAsReadLabel: ""
        )
    }

    private static func planDone(_ state: WatchTodayUiStatePlanDone, date: String, progress: Double) -> WatchGlance {
        let title = WatchText.text("plan_done_title")
        let days = WatchText.text("plan_done_days", Int(state.totalDays), Int(state.totalDays))
        return WatchGlance(
            date: date,
            isConnected: true,
            kicker: "BIBLE PLANNER",
            headline: title,
            detail: days,
            badge: nil,
            streakDays: nil,
            streakLabel: nil,
            faceTitle: title,
            faceDetail: days,
            dayText: nil,
            planProgress: progress,
            reading: nil,
            markAsReadLabel: ""
        )
    }

    private static func notConnected(date: String) -> WatchGlance {
        let title = WatchText.text("connect_account")
        let note = WatchText.text("connect_account_note")
        return WatchGlance(
            date: date,
            isConnected: false,
            kicker: "BIBLE PLANNER",
            headline: title,
            detail: note,
            badge: nil,
            streakDays: nil,
            streakLabel: nil,
            faceTitle: title,
            faceDetail: note,
            dayText: nil,
            planProgress: 0,
            reading: nil,
            markAsReadLabel: ""
        )
    }

    private static func streakDays(of days: Int32) -> Int? {
        days > 0 ? Int(days) : nil
    }

    private static func streakLabel(of days: Int32) -> String? {
        streakDays(of: days).map { WatchText.text("streak_days", $0) }
    }
}
