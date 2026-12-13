import Shared
import SwiftUI

/// The player's settings sheets. They belong to the player's state rather than the back stack, so the ViewModel says
/// which one is open: picking a language, speed or timer closes it there, and closing it any other way sends
/// `OnSheetDismiss`.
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
        case .subtitles: strings.text("subtitles")
        case .audioLanguage: strings.text("audio_language")
        case .speed: strings.text("speed")
        case .sleepTimer: strings.text("sleep_timer")
        }
    }

    @ViewBuilder
    private var content: some View {
        switch sheet {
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
    private var subtitles: some View {
        Section {
            Toggle(strings.text("show_subtitles"), isOn: Binding(
                get: { state.isSubtitlesEnabled },
                set: { isEnabled in onEvent(EpisodePlayerUiEventOnSubtitlesToggle(isEnabled: isEnabled)) }
            ))
            .tint(.accentColor)
        }
        Section {
            Toggle(strings.text("show_speaker"), isOn: Binding(
                get: { state.isSpeakerNameShown },
                set: { isEnabled in onEvent(EpisodePlayerUiEventOnSpeakerNameToggle(isEnabled: isEnabled)) }
            ))
            .tint(.accentColor)
        } footer: {
            Text(strings.text("show_speaker_description"))
        }
    }
}
