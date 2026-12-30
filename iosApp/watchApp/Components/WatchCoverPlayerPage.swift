import SwiftUI

/// The same page as `WatchPlayerPage` with a cover: the picture, with the text and the controls at the bottom of the
/// screen, so a longer title grows over the picture instead of pushing the controls down.
struct WatchCoverPlayerPage<Player: View, Options: View>: View {
    let title: String
    let details: [String]
    let time: String
    let cover: WatchCover
    let coverOpacity: Double
    @ViewBuilder let player: Player
    @ViewBuilder let options: (_ close: @escaping () -> Void) -> Options

    @State private var volumeFocusRequests = 0

    var body: some View {
        GeometryReader { screen in
            let insets = screen.safeAreaInsets
            ScrollView {
                VStack(spacing: 4) {
                    player
                    bottomRow
                }
                .padding(.bottom, 4)
                .frame(maxWidth: .infinity, minHeight: screen.size.height + insets.bottom, alignment: .bottom)
                .background(alignment: .top) {
                    WatchCoverImage(
                        cover: cover,
                        width: screen.size.width + insets.leading + insets.trailing,
                        topShade: WatchCoverImage.clockShade
                    )
                    .opacity(coverOpacity)
                    .offset(y: -insets.top)
                }
                .padding(.horizontal, 4)
            }
            .scrollBounceBehavior(.basedOnSize)
            .watchVolumeCrown(focusRequests: $volumeFocusRequests)
        }
        .watchPlayerOptions(
            title: title,
            details: details,
            onClose: { volumeFocusRequests += 1 },
            options: options
        )
    }

    private var bottomRow: some View {
        HStack(spacing: 6) {
            Text(time)
                .font(.caption2)
                .monospacedDigit()
                .foregroundStyle(.secondary)
            WatchVolumeIndicator(focusRequests: volumeFocusRequests)
        }
    }
}
