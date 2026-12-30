import SwiftUI
import WatchKit
import WatchShared

/// The options of a player, opened by the button at the top right, where the watch's own players keep theirs. They are apart
/// from the player because the crown is the volume there, and here it scrolls the list.
private struct WatchPlayerOptions<Options: View>: ViewModifier {
    let title: String
    let details: [String]
    let onClose: () -> Void
    @ViewBuilder let options: (_ close: @escaping () -> Void) -> Options

    @State private var isShown = false

    func body(content: Content) -> some View {
        content
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { isShown = true } label: { Image(systemName: "ellipsis") }
                        .accessibilityLabel(WatchText.text("player_more"))
                }
            }
            .sheet(isPresented: $isShown, onDismiss: onClose) {
                NavigationStack {
                    ScrollView {
                        VStack(spacing: 4) {
                            header
                            options { isShown = false }
                        }
                        .padding(.horizontal, 4)
                    }
                }
            }
    }

    private var header: some View {
        VStack(spacing: 2) {
            Text(title)
                .font(.headline)
            ForEach(details, id: \.self) { detail in
                Text(detail)
                    .font(.caption2)
                    .monospacedDigit()
                    .foregroundStyle(.secondary)
            }
        }
        .multilineTextAlignment(.center)
        .padding(.bottom, 6)
    }
}

/// Where the sound comes out. watchOS gives an app no way to open its list of outputs once it plays on one, so this opens
/// the system's own player, which has it.
struct WatchOutputRow: View {
    let device: WatchAudioDeviceModel?
    let onClick: () -> Void

    @State private var isSystemPlayerShown = false

    var body: some View {
        WatchValueButton(text: WatchText.text("player_output"), value: name) {
            onClick()
            isSystemPlayerShown = true
        }
        .navigationDestination(isPresented: $isSystemPlayerShown) { NowPlayingView() }
    }

    private var name: String {
        guard let device else { return "" }
        return device.isWatchSpeaker ? WatchText.text("player_this_watch") : device.name
    }
}

extension View {
    /// `onClose` gives the crown back to the volume, which the list takes while it is open.
    func watchPlayerOptions(
        title: String,
        details: [String],
        onClose: @escaping () -> Void,
        @ViewBuilder options: @escaping (_ close: @escaping () -> Void) -> some View
    ) -> some View {
        modifier(WatchPlayerOptions(title: title, details: details, onClose: onClose, options: options))
    }
}
