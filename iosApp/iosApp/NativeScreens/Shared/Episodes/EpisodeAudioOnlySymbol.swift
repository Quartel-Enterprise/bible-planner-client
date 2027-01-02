import Shared
import SwiftUI

/// The headphones where the picture would be, on the stage and in the mini player.
struct EpisodeAudioOnlySymbol: View {
    var body: some View {
        Image(systemName: "headphones")
            .font(.title)
            .foregroundStyle(EpisodeStageColors.progress)
            .accessibilityHidden(true)
    }
}
