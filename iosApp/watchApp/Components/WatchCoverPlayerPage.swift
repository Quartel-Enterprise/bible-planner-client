import SwiftUI

/// The same page as `WatchPlayerPage` with a cover: the first screen is the picture, with the text and the controls at its
/// bottom, so a longer title grows over the picture instead of pushing the controls down.
struct WatchCoverPlayerPage<Player: View, Options: View>: View {
    let title: String
    let time: String
    let cover: WatchCover
    let coverOpacity: Double
    @ViewBuilder let player: Player
    @ViewBuilder let options: Options

    @State private var volumeFocusRequests = 0

    var body: some View {
        GeometryReader { screen in
            let insets = screen.safeAreaInsets
            ScrollView {
                VStack(spacing: 4) {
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
                    VStack(spacing: 4) { options }
                        .padding(.top, 8)
                }
                .padding(.horizontal, 4)
            }
            .watchVolumeCrown(focusRequests: $volumeFocusRequests)
        }
        .navigationTitle {
            // The app's color is hard to read over a picture.
            Text(title)
                .foregroundStyle(.white)
        }
    }

    private var bottomRow: some View {
        HStack(spacing: 6) {
            Text(time)
                .font(.caption2)
                .monospacedDigit()
                .foregroundStyle(.secondary)
            // The system draws it 40 points wide whatever its frame, and the corners of the screen would cut that.
            WatchVolumeControl(focusRequests: volumeFocusRequests)
                .scaleEffect(0.5)
                .frame(width: 20, height: 20)
        }
    }
}
