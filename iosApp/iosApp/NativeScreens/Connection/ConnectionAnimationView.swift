import Lottie
import Shared
import SwiftUI

/// The book and the cloud that tell what happened, still for whoever turned motion off. The title says the same, so
/// VoiceOver skips it.
struct ConnectionAnimationView: View {
    let illustration: ConnectionIllustration
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceMotion) private var isMotionReduced

    var body: some View {
        picture
            .aspectRatio(320 / 220, contentMode: .fit)
            .id("\(illustration.fileKey)-\(colorScheme == .dark)")
            .accessibilityHidden(true)
    }

    @ViewBuilder
    private var picture: some View {
        let view = LottieView(animation: animation).resizable()
        if isMotionReduced {
            view.currentFrame(AnimationFrameTime(ConnectionAnimations.shared.STILL_FRAME))
        } else {
            view.looping()
        }
    }

    private var animation: LottieAnimation? {
        let json = ConnectionAnimations.shared.readJson(illustration: illustration, isDark: colorScheme == .dark)
        return try? LottieAnimation.from(data: Data(json.utf8))
    }
}
