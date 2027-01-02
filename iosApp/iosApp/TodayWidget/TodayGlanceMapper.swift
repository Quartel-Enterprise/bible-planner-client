import Shared

extension TodayGlance {
    /// In the language the app shows, which the widget's process can't read.
    static func glances(of widget: TodayWidgetModel) -> [TodayGlance] {
        let strings = ReadingPlanText(
            localization: NativeLocalization.of(languageTag: widget.languageTag),
            // The passages already come as text, in the same language.
            bookNames: [:]
        )
        return widget.days.map { TodayGlance($0, theme: widget.theme.name, strings: strings) }
    }

    private init(_ day: TodayWidgetDayModel, theme: String, strings: ReadingPlanText) {
        let mode = PlanModeKind(day.mode)
        let isDone = mode == .done
        let percent = day.planProgress.formatted(
            // Rounded down, since the last days of the plan would otherwise read as 100% with one still to read.
            .percent.precision(.fractionLength(0)).rounded(rule: .down).locale(strings.locale)
        )
        self.init(
            date: day.date,
            theme: theme,
            state: day.stateName,
            kicker: isDone ? strings.text("done_title") : strings.heroKicker(mode),
            kickerSymbol: isDone ? "checkmark.circle.fill" : strings.heroKickerSymbol(mode),
            headline: day.passagesLabel ?? strings.format("widget_days_read", Int(day.totalDays)),
            detail: isDone ? "" : strings.heroDayText(mode, dayIndex: day.dayIndex, totalDays: day.totalDays),
            badge: mode == .behind ? strings.text("chip_overdue") : nil,
            progress: day.planProgress,
            progressText: strings.format("widget_progress", percent),
            dayText: day.dayToRead == nil ? nil : String(day.dayIndex),
            reading: day.dayToRead.map {
                Reading(
                    weekNumber: Int($0.weekNumber),
                    dayNumber: Int($0.dayNumber),
                    planType: $0.readingPlanType.name
                )
            },
            markAsReadLabel: strings.text("mark_as_read")
        )
    }
}
