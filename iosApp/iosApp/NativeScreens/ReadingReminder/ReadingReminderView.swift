import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Maps the reading reminder sheet to text in the in-app language.
struct ReadingReminderText: Equatable, LocalizedStringTable {
    static let table = "ReadingReminder"

    let localization: NativeLocalization

    /// Only an iPhone pairs with a watch.
    var description: String {
        #if os(iOS)
        text(UIDevice.current.userInterfaceIdiom == .pad ? "description_no_watch" : "description")
        #else
        text("description_no_watch")
        #endif
    }

    /// "iPhone" or "iPad", as the system names the device it runs on.
    var blockedMessage: String {
        #if os(iOS)
        format("blocked", UIDevice.current.model)
        #else
        format("blocked", "Mac")
        #endif
    }
}

/// Keeps the reading reminder ViewModel for the sheet's lifetime and follows its state.
@Observable
final class ReadingReminderScreenModel {
    private(set) var state: ReadingReminderUiState? = nil
    /// The time on the wheel, or typed on the Mac, nil until it changes. It stays once saved, which takes a moment to reach the state.
    private(set) var pickedTime: ReadingReminderTime? = nil
    private(set) var isPickerOpen = false

    @ObservationIgnored private var hasChangedTime = false
    /// The last time sent to be saved, which reaches the state only a moment later.
    @ObservationIgnored private var sentTime: ReadingReminderTime? = nil
    @ObservationIgnored private let connection = ViewModelConnection<ReadingReminderViewModel> {
        try NativeViewModels.shared.createReadingReminder()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in
                    if action is ReadingReminderUiActionOpenNotificationSettings {
                        PlatformActions.openNotificationSettings()
                    }
                },
            ]
        }
    }

    func send(_ event: ReadingReminderUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func togglePicker() {
        if isPickerOpen {
            closePicker()
        } else {
            isPickerOpen = true
            hasChangedTime = false
            send(ReadingReminderUiEventOnTimeClick.shared)
        }
    }

    func pick(_ time: ReadingReminderTime) {
        pickedTime = time
    }

    /// The wheel reports every hour it goes by, so the time is saved when the picker or the sheet closes, or the app is
    /// left with it open; on the Mac also once the typing pauses. Closing the sheet closes the picker first, so the same time isn't sent twice.
    func savePickedTime() {
        guard let time = pickedTime, time != (sentTime ?? savedTime) else { return }
        sentTime = time
        hasChangedTime = true
        send(ReadingReminderUiEventOnTimeSelected(hour: Int32(time.hour), minute: Int32(time.minute)))
    }

    func dismiss() {
        closePicker()
        // The Mac's time field has no picker to close.
        savePickedTime()
        send(ReadingReminderUiEventOnDismiss.shared)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    /// The Mac's window can close within the typing's pause, without closing the sheet first.
    func clear() {
        savePickedTime()
        connection.clear()
    }

    private var savedTime: ReadingReminderTime? {
        guard let state,
              let content = NativeLoadable.shared.valueOrNull(loadable: state.content) as? ReadingReminderContentModel
        else { return nil }
        return ReadingReminderTime(content.time)
    }

    private func closePicker() {
        guard isPickerOpen else { return }
        savePickedTime()
        isPickerOpen = false
        if !hasChangedTime {
            send(ReadingReminderUiEventOnTimePickerDismiss.shared)
        }
    }
}

/// The reading reminder sheet: whether the app reminds of the day's reading, and at what time.
struct ReadingReminderView: View {
    let model: ReadingReminderScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ReadingReminderText(localization: localization)
        SheetNavigation(
            title: strings.text("title"),
            closeTitle: strings.text("close"),
            isClosedByReturn: false,
            onClose: model.dismiss
        ) {
            Form {
                if let state = model.state,
                   let content = NativeLoadable.shared.valueOrNull(loadable: state.content) as? ReadingReminderContentModel {
                    ReadingReminderSections(content: content, strings: strings, model: model)
                }
            }
        }
        // Back from the Settings app, where notifications may have been turned on.
        .onReceive(NotificationCenter.default.publisher(for: AppActivity.didBecomeActive)) { _ in
            model.send(ReadingReminderUiEventOnResume.shared)
        }
        .onReceive(NotificationCenter.default.publisher(for: AppActivity.willResignActive)) { _ in
            model.savePickedTime()
        }
        #if os(macOS)
        .onReceive(NotificationCenter.default.publisher(for: .macAppWillQuit)) { _ in
            model.savePickedTime()
        }
        #endif
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct ReadingReminderSections: View {
    private let blockedOpacity = 0.45
    #if os(macOS)
    /// Long enough to go from one digit to the next, so no half-typed time is saved on the way.
    private let typingPause = Duration.seconds(3)
    #endif

    let content: ReadingReminderContentModel
    let strings: ReadingReminderText
    let model: ReadingReminderScreenModel

    var body: some View {
        Section {
            Toggle(strings.text("every_day"), isOn: Binding(
                get: { content.isOn },
                set: { model.send(ReadingReminderUiEventOnToggleClick(isNewValueOn: $0)) }
            ))
            .tint(.accentColor)
            #if os(iOS)
            timeRow
            if model.isPickerOpen, !content.isBlockedBySystem {
                timePicker
                    .datePickerStyle(.wheel)
                    .labelsHidden()
                    .frame(maxWidth: .infinity)
            }
            #else
            // A Mac types the time in its row, so there is nothing to close that would save it: it is saved once the
            // typing pauses.
            timePicker
                .task(id: model.pickedTime) {
                    try? await Task.sleep(for: typingPause)
                    if !Task.isCancelled { model.savePickedTime() }
                }
                // A page opened from the profile covers it beside it without closing it.
                .onDisappear { model.savePickedTime() }
            #endif
        } footer: {
            if !content.isBlockedBySystem {
                Text(strings.description)
            }
        }
        .disabled(content.isBlockedBySystem)
        .opacity(content.isBlockedBySystem ? blockedOpacity : 1)
        if content.isBlockedBySystem {
            Section {
                Text(strings.blockedMessage)
            }
            Section {
                Button(strings.text("open_settings")) {
                    model.send(ReadingReminderUiEventOnOpenSettingsClick.shared)
                }
                .fontWeight(.semibold)
                .frame(maxWidth: .infinity)
            }
        }
    }

    private var shownTime: ReadingReminderTime {
        model.pickedTime ?? ReadingReminderTime(content.time)
    }

    #if os(iOS)
    private var timeRow: some View {
        Button {
            withAnimation { model.togglePicker() }
        } label: {
            LabeledContent(strings.text("time")) {
                Text(shownTime.text(locale: strings.locale))
                    .foregroundStyle(model.isPickerOpen ? AnyShapeStyle(.tint) : AnyShapeStyle(.secondary))
            }
            .contentShape(Rectangle())
        }
        .choiceRowButtonStyle()
        .foregroundStyle(.primary)
    }
    #endif

    private var timePicker: some View {
        DatePicker(
            strings.text("time"),
            selection: Binding(
                get: { shownTime.date },
                set: { model.pick(ReadingReminderTime(date: $0)) }
            ),
            displayedComponents: .hourAndMinute
        )
        .environment(\.locale, UserClock.locale(strings.locale))
    }
}

/// Builds the reading reminder sheet with its own screen model.
enum ReadingReminderScreens {
    static func readingReminder() -> any NativeSheetScreen {
        let model = ReadingReminderScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: ReadingReminderView(model: model),
            style: .fullHeightSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.dismiss()
            },
            onDispose: model.clear
        )
        screen.profilePaneKind = .readingReminder
        return screen
    }
}
