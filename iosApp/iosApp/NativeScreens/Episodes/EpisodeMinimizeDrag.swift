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

/// Follows a downward drag that starts on the stage, above its progress bar, so the bar's scrubbing and the stage's
/// taps keep their own gestures; a drag that starts sideways is left alone to its end.
struct EpisodeMinimizeDragModifier: ViewModifier {
    /// Off where the stage sits in a scrolling column, which keeps a downward drag for scrolling back up; back and the
    /// chevron still minimize there.
    var isDragEnabled = true

    /// The bottom of the stage, where the progress bar takes the drags.
    private static let barZoneHeight: CGFloat = 32

    /// Set by the player's page, so each layout's stage drags the page into the mini player.
    /// Why: the model and not closures over it, which are new on every playback tick: a changed environment rebuilds the
    /// stage's open menu, and the tap in progress is lost (`EpisodeStageMenu`).
    @Environment(EpisodePlayerScreenModel.self) private var model: EpisodePlayerScreenModel?
    @State private var phase = Phase.idle
    /// Counts the drags, so the late clean-up of one that the system cut short never touches the next.
    @State private var generation = 0
    /// This stage among the ones the page's layouts draw.
    @State private var stageId = UUID()
    /// Kept here too, as it may be measured before the stage appears.
    @State private var stageFrame: CGRect?
    @GestureState private var isTracking = false

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame in
                stageFrame = frame
                model?.stageMoved(stageId, to: frame)
            }
            .onAppear { model?.stageAppeared(stageId, frame: stageFrame) }
            .simultaneousGesture(drag, isEnabled: model != nil && isDragEnabled)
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
            .onDisappear {
                model?.stageDisappeared(stageId)
                cancelIfActive()
            }
    }

    private var drag: some Gesture {
        DragGesture(minimumDistance: 12, coordinateSpace: .local)
            .updating($isTracking) { _, isTracking, _ in isTracking = true }
            .onChanged { value in
                switch phase {
                case .idle:
                    generation += 1
                    let isDown = value.translation.height > abs(value.translation.width)
                    let isAboveBar = value.startLocation.y < (stageFrame?.height ?? .infinity) - Self.barZoneHeight
                    phase = isDown && isAboveBar && send(.began) ? .active : .rejected
                    if phase == .active { send(.changed(translation: value.translation.height)) }
                case .active:
                    send(.changed(translation: value.translation.height))
                case .rejected:
                    break
                }
            }
            .onEnded { value in
                if phase == .active {
                    send(.ended(
                        translation: value.translation.height,
                        predictedTranslation: value.predictedEndTranslation.height
                    ))
                }
                phase = .idle
            }
    }

    @discardableResult
    private func send(_ drag: EpisodeMinimizeDrag) -> Bool {
        model?.onMinimizeDrag?(drag) ?? false
    }

    private func cancelIfActive() {
        if phase == .active { send(.cancelled) }
        phase = .idle
    }

    private enum Phase {
        case idle
        case active
        case rejected
    }
}
#endif
