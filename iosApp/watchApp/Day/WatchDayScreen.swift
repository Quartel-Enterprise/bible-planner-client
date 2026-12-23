import SwiftUI
import WatchShared

/// The passages of a day, each marked with a tap, and how far the plan is.
struct WatchDayScreen: View {
    let day: PlanDayLocationModel
    let onDayComplete: (PlanDayLocationModel) -> Void
    let onClose: () -> Void

    var body: some View {
        WatchPresenterView(createHolder: { try WatchScreens.shared.createDay(day: day) }, onAction: handle) { uiState, presenter in
            if let state = uiState as? WatchDayUiStateLoaded {
                WatchDayView(state: state) { row in presenter.onEvent(event: WatchDayUiEventOnPassageReadToggle(row: row)) }
            } else {
                ProgressView()
            }
        }
    }

    private func handle(_ action: any WatchDayUiAction) {
        switch action {
        case let action as WatchDayUiActionShowDayComplete: onDayComplete(action.day)
        case is WatchDayUiActionClose: onClose()
        default: break
        }
    }
}

private struct WatchDayView: View {
    let state: WatchDayUiStateLoaded
    let onToggle: (WatchDayPassageModel) -> Void

    var body: some View {
        List {
            Text(WatchText.text("day_read_passages", Int(state.readPassages), state.passages.count))
                .font(.footnote)
                .foregroundStyle(.secondary)
                .listRowBackground(Color.clear)
            ForEach(state.passages, id: \.rowId) { row in
                passageRow(row)
            }
            planProgress
            if let updatedText {
                Text(updatedText)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .listRowBackground(Color.clear)
            }
        }
        .navigationTitle {
            Text(WatchText.text("day_title", Int(state.dayIndex)))
                .foregroundStyle(.tint)
        }
    }

    private func passageRow(_ row: WatchDayPassageModel) -> some View {
        let label = WatchScreens.shared.getReadingLabel(passages: [row.passage])
        return Button {
            onToggle(row)
        } label: {
            HStack {
                Text(label)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: row.passage.isRead ? "checkmark.circle.fill" : "circle")
                    .font(.title3)
                    .foregroundStyle(row.passage.isRead ? AnyShapeStyle(.tint) : AnyShapeStyle(.tertiary))
            }
        }
        .accessibilityRepresentation {
            Toggle(label, isOn: Binding(get: { row.passage.isRead }, set: { _ in onToggle(row) }))
        }
    }

    private var planProgress: some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(WatchText.text("plan_progress"))
                .font(.caption2)
                .foregroundStyle(.secondary)
            Text(WatchText.text("plan_done_days", Int(state.readDays), Int(state.totalDays)))
                .fontWeight(.semibold)
            ProgressView(value: Double(state.readDays), total: Double(max(state.totalDays, 1)))
                .accessibilityHidden(true)
            Text(WatchText.text("remaining_days", Int(state.remainingDays)))
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
        .padding(.vertical, 6)
        .accessibilityElement(children: .combine)
    }

    /// With the date after today: days offline, the time alone would read as today's.
    private var updatedText: String? {
        guard let timestamp = state.lastSyncTimestamp?.doubleValue else { return nil }
        let date = Date(timeIntervalSince1970: timestamp / 1000)
        let time = Date.FormatStyle(locale: UserClock.locale(WatchText.locale)).hour().minute()
        return Calendar.current.isDateInToday(date)
            ? WatchText.text("updated_at", date.formatted(time))
            : WatchText.text("updated_on", date.formatted(time.day().month(.abbreviated)))
    }
}

private extension WatchDayPassageModel {
    var rowId: String {
        "\(passageIndex)-\(chapterIndex?.intValue ?? -1)"
    }
}
