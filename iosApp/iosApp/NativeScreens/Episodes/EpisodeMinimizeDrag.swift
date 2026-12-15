#if os(iOS)
import SwiftUI

/// A drag of the watch page's stage down, which the root turns into the interactive pop that shrinks the page into the
/// mini player (`EpisodeMinimizeAnimator`). Translations are in points, down being positive.
enum EpisodeMinimizeDrag {
    /// Answered with whether the pop started: not while the stack is already moving.
    case began
    case changed(translation: CGFloat)
    case ended(translation: CGFloat, predictedTranslation: CGFloat)
    case cancelled
}

/// A screen whose page leaves by shrinking into the mini player rather than sliding away: the root asks where its
/// stage is, to fly it there, and follows the drags of the stage.
protocol EpisodeMinimizingScreen: AnyObject {
    /// The stage's frame in the window, nil while there is none (full screen, loading).
    var stageFrame: CGRect? { get }
    var onMinimizeDrag: ((EpisodeMinimizeDrag) -> Bool)? { get set }
    /// Whether a mini player shows once the page leaves (not for a stopped episode), for the stage to land on.
    var landsInMiniPlayer: Bool { get }
}

/// Where the episode's mini player last drew its artwork in the window, in its card and in the tab bar's accessory, so
/// the root's minimize lands on the artwork itself rather than on a copy of the card's layout.
enum EpisodeMiniPlayerArtworkFrame {
    static var card: CGRect?
    static var accessory: CGRect?
}

private struct EpisodeMinimizeDragKey: EnvironmentKey {
    static let defaultValue: ((EpisodeMinimizeDrag) -> Bool)? = nil
}

private struct EpisodeStageFrameKey: EnvironmentKey {
    static let defaultValue: ((CGRect) -> Void)? = nil
}

extension EnvironmentValues {
    /// Set by the player's page, read by every stage slot, so each layout's stage drags the page into the mini player.
    var episodeMinimizeDrag: ((EpisodeMinimizeDrag) -> Bool)? {
        get { self[EpisodeMinimizeDragKey.self] }
        set { self[EpisodeMinimizeDragKey.self] = newValue }
    }

    var episodeStageFrame: ((CGRect) -> Void)? {
        get { self[EpisodeStageFrameKey.self] }
        set { self[EpisodeStageFrameKey.self] = newValue }
    }
}

/// Follows a downward drag that starts on the stage, above its progress bar, so the bar's scrubbing and the stage's
/// taps keep their own gestures; a drag that starts sideways is left alone to its end.
struct EpisodeMinimizeDragModifier: ViewModifier {
    /// Off where the stage sits in a scrolling column, which keeps a downward drag for scrolling back up; back and the
    /// chevron still minimize there.
    var isDragEnabled = true

    /// The bottom of the stage, where the progress bar takes the drags.
    private static let barZoneHeight: CGFloat = 32

    @Environment(\.episodeMinimizeDrag) private var onDrag
    @Environment(\.episodeStageFrame) private var onStageFrame
    @State private var phase = Phase.idle
    /// Counts the drags, so the late clean-up of one that the system cut short never touches the next.
    @State private var generation = 0
    @State private var stageHeight: CGFloat?
    @GestureState private var isTracking = false

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame in
                stageHeight = frame.height
                onStageFrame?(frame)
            }
            .simultaneousGesture(drag, isEnabled: onDrag != nil && isDragEnabled)
            // A drag the system cut short (a call, another touch taking over) ends no gesture, so the pop is put back.
            // On the next turn, after the gesture's own end, which settles a drag that ended as usual.
            .onChange(of: isTracking) { _, isTracking in
                guard !isTracking else { return }
                let endedGeneration = generation
                DispatchQueue.main.async {
                    guard generation == endedGeneration else { return }
                    cancelIfActive()
                }
            }
            // A stage that leaves mid-drag (full screen, a stopped episode) puts the pop back rather than leave it halfway.
            .onDisappear(perform: cancelIfActive)
    }

    private var drag: some Gesture {
        DragGesture(minimumDistance: 12, coordinateSpace: .local)
            .updating($isTracking) { _, isTracking, _ in isTracking = true }
            .onChanged { value in
                guard let onDrag else { return }
                switch phase {
                case .idle:
                    generation += 1
                    let isDown = value.translation.height > abs(value.translation.width)
                    let isAboveBar = value.startLocation.y < (stageHeight ?? .infinity) - Self.barZoneHeight
                    phase = isDown && isAboveBar && onDrag(.began) ? .active : .rejected
                    if phase == .active { _ = onDrag(.changed(translation: value.translation.height)) }
                case .active:
                    _ = onDrag(.changed(translation: value.translation.height))
                case .rejected:
                    break
                }
            }
            .onEnded { value in
                if phase == .active {
                    _ = onDrag?(.ended(
                        translation: value.translation.height,
                        predictedTranslation: value.predictedEndTranslation.height
                    ))
                }
                phase = .idle
            }
    }

    private func cancelIfActive() {
        if phase == .active { _ = onDrag?(.cancelled) }
        phase = .idle
    }

    private enum Phase {
        case idle
        case active
        case rejected
    }
}
#endif
