import Shared
import SwiftUI

/// The stage is artwork, dark in the light appearance too, so its colors don't follow the system's.
enum EpisodeStageColors {
    static let background = Color(red: 12 / 255, green: 14 / 255, blue: 22 / 255)
    static let text = Color.white
    static let mutedText = Color.white.opacity(0.72)
    static let accent = Color(red: 1, green: 215 / 255, blue: 0)
    static let scrim = Color.black.opacity(0.62)
    /// What darkens the picture under the scene's words on a large stage.
    static let wordsScrim = Color.black.opacity(0.4)
    /// The circles behind play and the previous and next episodes over the stage.
    static let buttonSurface = Color(red: 17 / 255, green: 19 / 255, blue: 27 / 255)
    /// The played part of the stage's bar and the audio only mark: state is drawn in the tint, its dark value here since
    /// the stage is always dark.
    static let progress = Color.accentColor
}

/// The scenes alone, as the watch page's stage and the mini player's video both play them.
struct EpisodeStagePicture: View {
    let scenes: [ActiveSceneModel]

    var body: some View {
        ZStack {
            EpisodeStageColors.background
            ForEach(StageScene.of(scenes)) { scene in
                StageSceneImage(scene: scene.model)
            }
            EllipticalGradient(
                stops: [
                    .init(color: .clear, location: 0.55),
                    .init(color: .black.opacity(0.55), location: 1),
                ],
                center: .center,
                startRadiusFraction: 0,
                endRadiusFraction: 0.75
            )
        }
        .accessibilityHidden(true)
    }
}

/// A scene with a stable identity: its picture without the grant and when it starts, so the same scene keeps its view
/// (and its fade) as its progress moves, and a renewed grant doesn't fade the picture in again.
private struct StageScene: Identifiable {
    let id: String
    let model: ActiveSceneModel

    static func of(_ scenes: [ActiveSceneModel]) -> [StageScene] {
        scenes.map { scene in
            StageScene(
                id: "\(scene.scene.imageCacheKey)@\(scene.scene.fromSeconds)",
                model: scene
            )
        }
    }
}

/// A scene's picture, which fades in over the one before it (the timeline keeps that one on for a moment, so the two
/// cross-fade) once it has loaded, and zooms or pans slowly with the scene's progress.
struct StageSceneImage: View {
    private static let kenBurnsZoom = 0.12
    /// The share of the width a pan travels each way, which the Picture-in-Picture window's frames follow too.
    static let panShift = 0.04

    let scene: ActiveSceneModel
    @State private var image: PlatformImage?
    @State private var isShown = false

    init(scene: ActiveSceneModel) {
        self.scene = scene
        _image = State(initialValue: EpisodeSceneImages.shared.cachedImage(forKey: scene.scene.imageCacheKey))
    }

    var body: some View {
        let progress = scene.progress
        let motion = SceneMotionKind(scene.scene.motion)
        let panShift = motion == .pan ? Self.panShift * (2 * progress - 1) : 0
        Color.clear
            .overlay {
                if let image {
                    Image(platformImage: image)
                        .resizable()
                        .scaledToFill()
                }
            }
            .scaleEffect(Self.zoom(motion: motion, progress: progress))
            .visualEffect { content, proxy in
                content.offset(x: proxy.size.width * panShift)
            }
            // The ViewModel moves the scene every tenth of a second; the zoom runs smoothly between two moves.
            .animation(.linear(duration: 0.1), value: progress)
            .opacity(isShown ? 1 : 0)
            .clipped()
            // Keyed by the URL so a renewed grant fetches a picture that failed again; a cached one stays a hit.
            .task(id: scene.scene.imageUrl) {
                if image == nil {
                    image = await EpisodeSceneImages.shared.image(
                        for: scene.scene.imageUrl,
                        key: scene.scene.imageCacheKey
                    )
                }
                guard image != nil, !isShown else { return }
                withAnimation(.easeInOut(duration: 0.6)) { isShown = true }
            }
    }

    static func zoom(motion: SceneMotionKind, progress: Double) -> Double {
        switch motion {
        case .zoomIn: 1 + kenBurnsZoom * progress
        case .zoomOut: 1 + kenBurnsZoom * (1 - progress)
        case .pan: 1 + kenBurnsZoom
        }
    }
}
