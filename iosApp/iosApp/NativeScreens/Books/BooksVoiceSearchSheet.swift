import Shared
import SwiftUI

/// The voice search sheet: listening, with what it understood so far, or "didn't catch that" with a retry.
struct BooksVoiceSearchSheet: View {
    let voiceSearch: any BookVoiceSearchState
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        let listening = voiceSearch as? BookVoiceSearchStateListening
        VStack(spacing: 12) {
            Image(systemName: "mic.fill")
                .font(.system(size: 30))
                .foregroundStyle(.white)
                .frame(width: 72, height: 72)
                .background(Color.accentColor, in: Circle())
                .accessibilityHidden(true)
            Text(strings.text(listening == nil ? "voice_not_understood" : "voice_listening"))
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.secondary)
                .accessibilityAddTraits(.isHeader)
            if let listening {
                if !listening.transcript.isEmpty {
                    Text("“\(listening.transcript)”")
                        .font(.title2)
                        .multilineTextAlignment(.center)
                        .accessibilityAddTraits(.updatesFrequently)
                }
            } else {
                Text(strings.text("voice_not_understood_message"))
                    .multilineTextAlignment(.center)
            }
            Text(strings.text("voice_hint"))
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
            HStack(spacing: 12) {
                Button(strings.text("voice_cancel")) {
                    onEvent(BooksUiEventOnVoiceSearchCancel.shared)
                }
                .buttonStyle(.bordered)
                if listening == nil {
                    Button(strings.text("voice_retry")) {
                        onEvent(BooksUiEventOnVoiceSearchRetry.shared)
                    }
                    .buttonStyle(.borderedProminent)
                }
            }
            .padding(.top, 4)
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .presentationDetents([.medium])
    }
}
