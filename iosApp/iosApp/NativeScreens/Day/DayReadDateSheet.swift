import Shared
import SwiftUI

/// Edits the day's completed date in the ViewModel's two steps: the date, then the time.
struct DayReadDateSheet: View {
    let picker: DayPickerKind
    let datePicker: DatePickerUiState
    let strings: DayText
    let onEvent: (DayUiEvent) -> Void

    @State private var date: Date
    @State private var time: Date

    init(
        picker: DayPickerKind,
        datePicker: DatePickerUiState,
        strings: DayText,
        onEvent: @escaping (DayUiEvent) -> Void
    ) {
        self.picker = picker
        self.datePicker = datePicker
        self.strings = strings
        self.onEvent = onEvent
        _date = State(initialValue: DayPickerDates.localDate(utcMillis: datePicker.initialTimestamp))
        _time = State(
            initialValue: Calendar.current.date(
                bySettingHour: Int(datePicker.initialHour),
                minute: Int(datePicker.initialMinute),
                second: 0,
                of: Date()
            ) ?? Date()
        )
    }

    var body: some View {
        NavigationStack {
            stepPicker
                .padding(.horizontal)
                .frame(maxHeight: .infinity, alignment: .top)
                .navigationTitle(strings.text(picker == .date ? "completed_date" : "select_time"))
                .inlineNavigationTitle()
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(strings.text("cancel")) {
                            onEvent(DayUiEventOnDismissPicker.shared)
                        }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        confirmButton
                    }
                }
        }
        .presentationDetents([.large])
        .environment(\.locale, UserClock.locale(strings.locale))
    }

    @ViewBuilder
    private var stepPicker: some View {
        switch picker {
        case .date:
            let latestDate = PlanDate(kotlinIsoDate: datePicker.selectableDates.latestSelectableDate.description)?.date
            DatePicker(
                strings.text("completed_date"),
                selection: $date,
                in: ...(latestDate ?? Date()),
                displayedComponents: .date
            )
            .datePickerStyle(.graphical)
            // The title says it already, and the Mac would draw it again beside the calendar.
            .labelsHidden()
        case .time:
            DatePicker(strings.text("select_time"), selection: $time, displayedComponents: .hourAndMinute)
                #if os(iOS)
                .datePickerStyle(.wheel)
                #else
                .datePickerStyle(.stepperField)
                #endif
                .labelsHidden()
        }
    }

    @ViewBuilder
    private var confirmButton: some View {
        switch picker {
        case .date:
            Button(strings.text("next")) {
                onEvent(DayUiEventOnDateSelected(utcDateMillis: DayPickerDates.utcMillis(localDate: date)))
            }
        case .time:
            Button(strings.text("done")) {
                let components = Calendar.current.dateComponents([.hour, .minute], from: time)
                onEvent(
                    DayUiEventOnEditReadDate(hour: Int32(components.hour ?? 0), minute: Int32(components.minute ?? 0))
                )
            }
        }
    }
}
