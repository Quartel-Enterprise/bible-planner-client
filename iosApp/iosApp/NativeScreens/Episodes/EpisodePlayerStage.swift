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

/// The 16:9 stage of an episode: its scenes with their slow zoom or pan, the elements the timeline shows over them,
/// who speaks, the subtitle, and the card that covers it while it loads, after a failure and at the end.
///
/// Full screen, the picture runs under the bars and the notch while what sits over it keeps to the safe area. While the
/// watch page's controls show, the speaker and the subtitle wait under them (`areCaptionsShown`), and a card over the
/// stage reads alone, without the scene's words behind it.
struct EpisodeStageView: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let isFullScreen: Bool
    var areCaptionsShown = true
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        ZStack {
            // Clipped before it runs under the safe areas, so the zoomed picture fills them rather than being cut back.
            picture
                .clipped()
                .ignoresSafeArea(edges: isFullScreen ? .all : [])
            overlays
        }
    }

    /// Animated apart from the picture, whose scenes fade at their own pace.
    private var overlays: some View {
        ZStack {
            if isShowingElements, EpisodeStageScale.hasLargeStage {
                // The words lie on whatever the picture has there, so it steps back while they show.
                EpisodeStageColors.wordsScrim
                    .ignoresSafeArea(edges: isFullScreen ? .all : [])
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
                    .transition(.opacity)
            }
            if !state.isShowingStatusOverlay {
                EpisodeStageScaled { words }
                    .transition(.opacity)
            } else {
                EpisodeStatusOverlay(state: state, strings: strings, isFullScreen: isFullScreen, onEvent: onEvent)
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.3), value: isShowingElements)
        .animation(.easeInOut(duration: 0.3), value: state.isShowingStatusOverlay)
    }

    private var isShowingElements: Bool {
        !state.isShowingStatusOverlay && state.frame?.elements.isEmpty == false
    }

    private var picture: some View {
        EpisodeStagePicture(scenes: state.frame?.scenes ?? [])
    }

    /// The scene's elements, who speaks and the subtitle.
    private var words: some View {
        ZStack {
            if isShowingElements, let elements = state.frame?.elements {
                StageElementsArea {
                    EpisodeStageElements(elements: elements, strings: strings) { reference in
                        onEvent(EpisodePlayerUiEventOnReferenceClick(reference: reference))
                    }
                }
                .transition(.opacity)
            }
            if let speakerName = state.speakerName, areCaptionsShown {
                StageSpeakerChip(name: speakerName, strings: strings)
                    .padding(12)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            }
            if let subtitle = state.subtitle, areCaptionsShown {
                StageSubtitle(subtitle: subtitle, strings: strings)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 14)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
            }
        }
    }
}

/// Where the scene's words lie, which leaves room for the subtitle under them as both grow with the stage.
private struct StageElementsArea<Content: View>: View {
    @ViewBuilder let content: Content
    @Environment(\.episodeStageScale) private var scale

    var body: some View {
        Group {
            // An iPhone draws no shadow at all, rather than an invisible one on every frame.
            if EpisodeStageScale.hasLargeStage {
                StageFit { content }
                    .shadow(color: .black.opacity(0.6), radius: 4 * scale)
            } else {
                StageFit { content }
            }
        }
        .padding(.horizontal, 20 * scale)
        .padding(.vertical, 20 + 60 * (scale - 1))
    }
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

/// Lays `content` out at the stage's width and scales it down to fit when it is taller than the stage, as a grid of
/// many rows on a phone's small stage is.
struct StageFit<Content: View>: View {
    @ViewBuilder let content: Content
    @State private var contentHeight: CGFloat = 0

    var body: some View {
        GeometryReader { proxy in
            let scale = contentHeight > proxy.size.height && contentHeight > 0
                ? proxy.size.height / contentHeight
                : 1
            content
                .fixedSize(horizontal: false, vertical: true)
                .frame(width: proxy.size.width)
                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { contentHeight = $0 }
                .scaleEffect(scale)
                .frame(width: proxy.size.width, height: proxy.size.height)
        }
    }
}

private struct StageSpeakerChip: View {
    let name: String
    let strings: EpisodePlayerText
    @Environment(\.episodeStageScale) private var scale

    var body: some View {
        Label {
            // The wave already says who speaks, so the chip shows the name alone; VoiceOver still reads "speaking".
            Text(name)
                .episodeStageFont(.caption, weight: .medium)
                .foregroundStyle(EpisodeStageColors.text)
                .accessibilityLabel(strings.format("speaking", name))
        } icon: {
            Image(systemName: "waveform")
                .episodeStageFont(.caption)
                .foregroundStyle(EpisodeStageColors.accent)
        }
        .padding(.horizontal, 10 * scale)
        .padding(.vertical, 4 * scale)
        .background(.black.opacity(0.45), in: Capsule())
    }
}

private struct StageSubtitle: View {
    let subtitle: EpisodeSubtitleUiModel
    let strings: EpisodePlayerText
    @Environment(\.episodeStageScale) private var scale

    var body: some View {
        text
            .episodeStageFont(.subheadline)
            .foregroundStyle(EpisodeStageColors.text)
            .multilineTextAlignment(.center)
            .padding(.horizontal, 10 * scale)
            .padding(.vertical, 4 * scale)
            .background(.black.opacity(0.62), in: RoundedRectangle(cornerRadius: 6 * scale))
            .accessibilityAddTraits(.updatesFrequently)
    }

    /// The speaker's name in bold before the line, when the person asked to see who speaks.
    private var text: Text {
        let line = Text(subtitle.text)
        guard let speakerName = subtitle.speakerName else { return line }
        return Text("\(Text(strings.format("subtitle_speaker", speakerName)).bold()) \(line)")
    }
}

/// Loading before the first frame, a failure and the end of the episode cover the stage, in either mode, where the
/// person looks.
struct EpisodeStatusOverlay: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    /// Full screen, the scrim covers the picture under the safe areas too, while the card keeps inside them.
    let isFullScreen: Bool
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        ZStack {
            EpisodeStageColors.scrim
                .ignoresSafeArea(edges: isFullScreen ? .all : [])
            StageFit {
                VStack(spacing: 10) {
                    content
                }
                .frame(maxWidth: .infinity)
            }
            .padding(20)
        }
    }

    @ViewBuilder
    private var content: some View {
        switch state.statusKind {
        case .loading:
            ProgressView()
                .controlSize(.large)
                .tint(EpisodeStageColors.text)
            bodyText(strings.text("loading"))
        case .failed:
            let isOffline = state.failure == .noConnection
            titleText(strings.text(isOffline ? "offline_title" : "failed_title"))
            bodyText(strings.text(isOffline ? "offline_body" : "failed_body"))
            primaryButton("retry") { onEvent(EpisodePlayerUiEventOnRetryClick.shared) }
        case .ended:
            ended
        case .playing, .paused:
            EmptyView()
        }
    }

    /// A free next episode plays on after a countdown the person can cancel; a locked one offers Pro and listening
    /// again instead, and the last episode of the series only offers listening again.
    @ViewBuilder
    private var ended: some View {
        let replay = { onEvent(EpisodePlayerUiEventOnReplayClick.shared) }
        let playNext = { onEvent(EpisodePlayerUiEventOnNextEpisodeClick.shared) }
        if let next = state.nextEpisode {
            Text(strings.nextKicker(next, countdownSeconds: state.countdownSeconds).uppercased(with: strings.locale))
                .font(.caption.weight(.semibold))
                .foregroundStyle(EpisodeStageColors.accent)
                .multilineTextAlignment(.center)
                .contentTransition(.numericText())
            titleText(strings.format("next_title", next.title))
            HStack(spacing: 10) {
                if next.isLocked {
                    primaryButton("see_pro", action: playNext)
                    secondaryButton("listen_again", action: replay)
                } else if state.countdownSeconds != nil {
                    primaryButton("listen_now", action: playNext)
                    secondaryButton("cancel") { onEvent(EpisodePlayerUiEventOnCountdownCancelClick.shared) }
                } else {
                    primaryButton("listen_now", action: playNext)
                    secondaryButton("listen_again", action: replay)
                }
            }
        } else {
            titleText(strings.text("finished"))
            primaryButton("listen_again", action: replay)
        }
    }

    private func titleText(_ text: String) -> some View {
        Text(text)
            .font(.system(.title3, design: .serif).weight(.semibold))
            .foregroundStyle(EpisodeStageColors.text)
            .multilineTextAlignment(.center)
            .accessibilityAddTraits(.isHeader)
    }

    private func bodyText(_ text: String) -> some View {
        Text(text)
            .font(.subheadline)
            .foregroundStyle(EpisodeStageColors.mutedText)
            .multilineTextAlignment(.center)
    }

    private func primaryButton(_ key: String, action: @escaping () -> Void) -> some View {
        Button(strings.text(key), action: action)
            .buttonStyle(.borderedProminent)
            .buttonBorderShape(.capsule)
    }

    private func secondaryButton(_ key: String, action: @escaping () -> Void) -> some View {
        Button(strings.text(key), action: action)
            .buttonStyle(.bordered)
            .buttonBorderShape(.capsule)
            .tint(EpisodeStageColors.text)
    }
}
