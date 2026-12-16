import Shared
import SwiftUI

/// The voice search sheet: listening with what it understood so far, "didn't catch that" with a retry, or the
/// microphone blocked with a way to the settings. With more than one microphone (the Mac), it also picks one.
struct BooksVoiceSearchSheet: View {
    let voiceSearch: any BookVoiceSearchState
    let microphonePicker: BookMicrophonePickerModel?
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: voiceSearch is BookVoiceSearchStateMicrophoneDenied ? "mic.slash.fill" : "mic.fill")
                .font(.system(size: 30))
                .foregroundStyle(.white)
                .frame(width: 72, height: 72)
                .background(Color.accentColor, in: Circle())
                .accessibilityHidden(true)
            content
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .presentationDetents([.medium])
    }

    @ViewBuilder
    private var content: some View {
        if let listening = voiceSearch as? BookVoiceSearchStateListening {
            title("voice_listening")
            if !listening.transcript.isEmpty {
                Text("“\(listening.transcript)”")
                    .font(.title2)
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.updatesFrequently)
            }
            hint
            microphoneMenu
            buttons(primaryKey: nil, primaryEvent: nil, cancelEvent: BooksUiEventOnVoiceSearchCancel.shared)
        } else if voiceSearch is BookVoiceSearchStateNotUnderstood {
            title("voice_not_understood")
            message("voice_not_understood_message")
            hint
            microphoneMenu
            buttons(
                primaryKey: "voice_retry",
                primaryEvent: BooksUiEventOnVoiceSearchRetry.shared,
                cancelEvent: BooksUiEventOnVoiceSearchCancel.shared
            )
        } else if voiceSearch is BookVoiceSearchStateMicrophoneDenied {
            title("microphone_denied_title")
            message("microphone_denied_message")
            buttons(
                primaryKey: "microphone_open_settings",
                primaryEvent: BooksUiEventOnMicrophoneSettingsClick.shared,
                cancelEvent: BooksUiEventOnMicrophoneDeniedDismiss.shared,
                cancelKey: "microphone_not_now"
            )
        }
    }

    private func title(_ key: String) -> some View {
        Text(strings.text(key))
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(.secondary)
            .accessibilityAddTraits(.isHeader)
    }

    private func message(_ key: String) -> some View {
        Text(strings.text(key))
            .multilineTextAlignment(.center)
    }

    private var hint: some View {
        Text(strings.text("voice_hint"))
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .multilineTextAlignment(.center)
    }

    @ViewBuilder
    private var microphoneMenu: some View {
        if let microphonePicker {
            let selection = Binding(
                get: { microphonePicker.selectedId },
                set: { onEvent(BooksUiEventOnMicrophoneSelect(microphoneId: $0)) }
            )
            Picker(strings.text("microphone"), selection: selection) {
                ForEach(microphonePicker.microphones, id: \.id) { microphone in
                    Label(microphone.name, systemImage: "mic")
                        .tag(microphone.id)
                }
            }
            .pickerStyle(.menu)
            .fixedSize()
        }
    }

    private func buttons(
        primaryKey: String?,
        primaryEvent: BooksUiEvent?,
        cancelEvent: BooksUiEvent,
        cancelKey: String = "voice_cancel"
    ) -> some View {
        HStack(spacing: 12) {
            Button(strings.text(cancelKey)) {
                onEvent(cancelEvent)
            }
            .buttonStyle(.bordered)
            if let primaryKey, let primaryEvent {
                Button(strings.text(primaryKey)) {
                    onEvent(primaryEvent)
                }
                .buttonStyle(.borderedProminent)
            }
        }
        .padding(.top, 4)
    }
}
