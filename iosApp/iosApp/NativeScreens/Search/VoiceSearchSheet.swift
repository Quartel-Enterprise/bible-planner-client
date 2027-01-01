import Shared
import SwiftUI

/// What the person does in the voice search sheet, which each screen turns into its own ViewModel's events.
enum VoiceSearchSheetAction {
    case cancel
    case retry
    case openSettings
    /// Closes the microphone blocked message.
    case dismissDenied
    case selectMicrophone(String)
}

/// The voice search sheet: listening with what it understood so far, "didn't catch that" with a retry, or the
/// microphone blocked with a way to the settings. With more than one microphone (the Mac), it also picks one.
struct VoiceSearchSheet: View {
    let voiceSearch: any BookVoiceSearchState
    let microphonePicker: BookMicrophonePickerModel?
    let strings: SearchText
    /// What to say, from the screen: a book's name on Books, a book or a chapter on Episodes.
    let hint: String
    let onAction: (VoiceSearchSheetAction) -> Void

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
            hintText
            microphoneMenu
            buttons(primaryKey: nil, primaryAction: nil, cancelAction: .cancel)
        } else if voiceSearch is BookVoiceSearchStateNotUnderstood {
            title("voice_not_understood")
            message("voice_not_understood_message")
            hintText
            microphoneMenu
            buttons(primaryKey: "voice_retry", primaryAction: .retry, cancelAction: .cancel)
        } else if voiceSearch is BookVoiceSearchStateMicrophoneDenied {
            title("microphone_denied_title")
            message("microphone_denied_message")
            buttons(
                primaryKey: "microphone_open_settings",
                primaryAction: .openSettings,
                cancelAction: .dismissDenied,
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

    private var hintText: some View {
        Text(hint)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .multilineTextAlignment(.center)
    }

    @ViewBuilder
    private var microphoneMenu: some View {
        if let microphonePicker {
            let selection = Binding(
                get: { microphonePicker.selectedId },
                set: { onAction(.selectMicrophone($0)) }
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
        primaryAction: VoiceSearchSheetAction?,
        cancelAction: VoiceSearchSheetAction,
        cancelKey: String = "voice_cancel"
    ) -> some View {
        HStack(spacing: 12) {
            Button(strings.text(cancelKey)) {
                onAction(cancelAction)
            }
            .buttonStyle(.bordered)
            if let primaryKey, let primaryAction {
                Button(strings.text(primaryKey)) {
                    onAction(primaryAction)
                }
                .buttonStyle(.borderedProminent)
            }
        }
        .padding(.top, 4)
    }
}

#if os(macOS)
/// The Mac's voice search microphone, shown only where the device recognizes speech in the app language. The Mac's
/// search field takes no button of its own, so it sits in the bar beside the screen's other buttons; on iOS
/// `searchFieldMicrophone` puts it inside the field.
struct VoiceSearchButton: View {
    let strings: SearchText
    let action: () -> Void

    var body: some View {
        if VoiceSearchRecognizer.isAvailable(languageTag: strings.localization.appLanguageTag) {
            Button(action: action) {
                Label(strings.text("voice_search"), systemImage: "mic")
            }
        }
    }
}
#endif

extension View {
    /// Presents the voice search sheet while `voiceSearch` is shown. A swipe down closes it as its own dismiss button
    /// does; when the ViewModel hides it, SwiftUI sets nothing.
    func voiceSearchSheet(
        voiceSearch: (any BookVoiceSearchState)?,
        microphonePicker: BookMicrophonePickerModel?,
        strings: SearchText,
        hint: String,
        onAction: @escaping (VoiceSearchSheetAction) -> Void
    ) -> some View {
        modifier(
            VoiceSearchSheetPresenter(
                voiceSearch: voiceSearch,
                microphonePicker: microphonePicker,
                strings: strings,
                hint: hint,
                onAction: onAction
            )
        )
    }
}

private struct VoiceSearchSheetPresenter: ViewModifier {
    let voiceSearch: (any BookVoiceSearchState)?
    let microphonePicker: BookMicrophonePickerModel?
    let strings: SearchText
    let hint: String
    let onAction: (VoiceSearchSheetAction) -> Void

    @State private var shownVoiceSearch: (any BookVoiceSearchState)?

    /// Changes whenever the sheet should show something else, including each new transcript.
    private var voiceSearchKind: String {
        guard let voiceSearch else { return "" }
        if let listening = voiceSearch as? BookVoiceSearchStateListening { return "listening:\(listening.transcript)" }
        return String(describing: type(of: voiceSearch))
    }

    private var isShown: Binding<Bool> {
        Binding(
            get: { voiceSearch != nil && !(voiceSearch is BookVoiceSearchStateHidden) },
            set: { isShown in
                guard !isShown else { return }
                onAction(voiceSearch is BookVoiceSearchStateMicrophoneDenied ? .dismissDenied : .cancel)
            }
        )
    }

    func body(content: Content) -> some View {
        content
            // Why: a blocked microphone shows in the same sheet; an alert presented while the sheet leaves never appears.
            .sheet(isPresented: isShown) {
                if let shownVoiceSearch {
                    VoiceSearchSheet(
                        voiceSearch: shownVoiceSearch,
                        microphonePicker: microphonePicker,
                        strings: strings,
                        hint: hint,
                        onAction: onAction
                    )
                }
            }
            .onChange(of: voiceSearchKind, initial: true) {
                // Keeps what the sheet showed while it slides away, instead of redrawing it for the hidden state.
                if let voiceSearch, !(voiceSearch is BookVoiceSearchStateHidden) {
                    shownVoiceSearch = voiceSearch
                }
            }
    }
}
