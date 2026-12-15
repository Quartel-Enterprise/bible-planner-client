import Shared
import SwiftUI

/// The player's settings sheets. They belong to the player's state rather than the back stack, so the ViewModel says
/// which one is open: picking a language, speed or timer closes it there, and closing it any other way sends
/// `OnSheetDismiss`. The gear opens the settings root, a half sheet whose settings with a value open their own sheet
/// in its place, while its switches change at once so the stage behind follows them.
struct EpisodePlayerSettingsSheet: View {
    let sheet: EpisodePlayerSheetKind
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        SheetNavigation(
            title: title,
            closeTitle: strings.text("close_sheet"),
            onClose: { onEvent(EpisodePlayerUiEventOnSheetDismiss.shared) }
        ) {
            Form {
                content
            }
        }
        .environment(\.locale, strings.locale)
        .presentationDetents([.medium, .large])
        #if os(macOS)
        .frame(minWidth: 360, idealWidth: 400, minHeight: 300, idealHeight: 360)
        #endif
    }

    private var title: String {
        switch sheet {
        case .settings: strings.text("settings")
        case .subtitles: strings.text("subtitles")
        case .audioLanguage: strings.text("audio_language")
        case .speed: strings.text("speed")
        case .sleepTimer: strings.text("sleep_timer")
        }
    }

    @ViewBuilder
    private var content: some View {
        switch sheet {
        case .settings:
            settings
        case .subtitles:
            subtitles
        case .audioLanguage:
            Section {
                ForEach(state.languages, id: \.self) { language in
                    CheckmarkRow(title: strings.languageName(language), isSelected: language == state.language) {
                        onEvent(EpisodePlayerUiEventOnLanguageClick(language: language))
                    }
                }
            } footer: {
                Text(strings.text("audio_language_description"))
            }
        case .speed:
            Section {
                ForEach(state.speedOptions.map(\.floatValue), id: \.self) { speed in
                    CheckmarkRow(title: strings.speed(speed), isSelected: speed == state.speed) {
                        onEvent(EpisodePlayerUiEventOnSpeedClick(speed: speed))
                    }
                }
            }
        case .sleepTimer:
            Section {
                ForEach(state.sleepTimer.options, id: \.self) { option in
                    CheckmarkRow(
                        title: strings.sleepTimerOption(option),
                        isSelected: option == state.sleepTimer.selectedOption
                    ) {
                        onEvent(EpisodePlayerUiEventOnSleepTimerClick(option: option))
                    }
                }
            } footer: {
                if let remaining = NativeEpisodePlayer.shared.getRemainingSeconds(sleepTimer: state.sleepTimer) {
                    Text(strings.format("sleep_timer_remaining", strings.clock(remaining.doubleValue)))
                        .monospacedDigit()
                }
            }
        }
    }

    @ViewBuilder
    private var settings: some View {
        Section {
            valueRow("speed", systemImage: "gauge.with.dots.needle.67percent", value: strings.speed(state.speed), sheet: .speed)
            valueRow(
                "subtitles",
                systemImage: "captions.bubble",
                value: strings.text(state.isSubtitlesEnabled ? "on" : "off"),
                sheet: .subtitles
            )
            toggleRow("show_speaker", systemImage: "person.wave.2", isOn: state.isSpeakerNameShown) { isEnabled in
                onEvent(EpisodePlayerUiEventOnSpeakerNameToggle(isEnabled: isEnabled))
            }
            valueRow(
                "audio_language",
                systemImage: "globe",
                value: strings.languageName(state.language),
                sheet: .audioLanguage
            )
            valueRow("sleep_timer", systemImage: "moon.zzz", value: sleepTimerValue, sheet: .sleepTimer)
            toggleRow("audio_only", systemImage: "headphones", isOn: state.isAudioOnly) { isEnabled in
                onEvent(EpisodePlayerUiEventOnAudioOnlyToggle(isEnabled: isEnabled))
            }
            toggleRow("autoplay_next", systemImage: "text.line.first.and.arrowtriangle.forward", isOn: state.isAutoPlayNextEnabled) { isEnabled in
                onEvent(EpisodePlayerUiEventOnAutoPlayNextToggle(isEnabled: isEnabled))
            }
        }
    }

    private var sleepTimerValue: String {
        if let remaining = NativeEpisodePlayer.shared.getRemainingSeconds(sleepTimer: state.sleepTimer) {
            return strings.clock(remaining.doubleValue)
        }
        return strings.sleepTimerOption(state.sleepTimer.selectedOption)
    }

    private func valueRow(
        _ key: String,
        systemImage: String,
        value: String,
        sheet: EpisodePlayerSheet
    ) -> some View {
        Button {
            onEvent(EpisodePlayerUiEventOnSheetOpen(sheet: sheet))
        } label: {
            LabeledContent {
                HStack(spacing: 6) {
                    Text(value)
                    Image(systemName: "chevron.forward")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .accessibilityHidden(true)
                }
            } label: {
                Label(strings.text(key), systemImage: systemImage)
            }
            .contentShape(Rectangle())
        }
        .choiceRowButtonStyle()
        .foregroundStyle(.primary)
    }

    private func toggleRow(
        _ key: String,
        systemImage: String,
        isOn: Bool,
        onToggle: @escaping (Bool) -> Void
    ) -> some View {
        Toggle(isOn: Binding(get: { isOn }, set: onToggle)) {
            Label(strings.text(key), systemImage: systemImage)
        }
        .tint(.accentColor)
    }

    @ViewBuilder
    private var subtitles: some View {
        Section {
            Toggle(strings.text("show_subtitles"), isOn: Binding(
                get: { state.isSubtitlesEnabled },
                set: { isEnabled in onEvent(EpisodePlayerUiEventOnSubtitlesToggle(isEnabled: isEnabled)) }
            ))
            .tint(.accentColor)
        }
    }
}
