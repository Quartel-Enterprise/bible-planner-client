import Shared
import SwiftUI

/// The watch page's stage: the episode's picture with its controls over it. One tap shows or hides them, and they hide
/// by themselves a moment after the last touch while it plays (not under VoiceOver, which offers to show and hide them);
/// a double tap on the left or right third skips. A card over the stage (loading, a failure, the end) brings its own
/// buttons, so the controls and the bar step aside, while the way out of the player, or of full screen, stays.
///
/// `onPanelClick` adds the episodes and transcript button over a full screen stage. Without `hasControls` (the top half of
/// a half folded iPhone Duo, whose controls are real buttons on the bottom half) the stage only shows the episode.
struct EpisodeWatchStage: View {
    private static let controlsTimeout: Swift.Duration = .seconds(3)

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let isFullScreen: Bool
    let onFullScreenToggle: () -> Void
    var onPanelClick: (() -> Void)? = nil
    var hasControls = true
    /// The video's menu, opened by a right-click or a long press anywhere on the stage but its progress bar.
    var menu: AnyView? = nil
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var areControlsShown = false
    /// Where a drag of the bar is, shown as the time until the person lets go.
    @State private var scrubFraction: Double?
    /// Bumped on every touch of the controls, so the timer that hides them starts over.
    @State private var lastTouch = 0
    /// The width the double tap's thirds are measured on.
    @State private var stageWidth: CGFloat?
    @Environment(\.accessibilityVoiceOverEnabled) private var isVoiceOverEnabled

    private var isCovered: Bool {
        state.isShowingStatusOverlay
    }

    var body: some View {
        ZStack {
            withMenu(layers)
            if !isCovered, hasControls {
                StageProgressBar(
                    state: state,
                    strings: strings,
                    isExpanded: areControlsShown,
                    onScrub: { fraction in
                        scrubFraction = fraction
                        lastTouch += 1
                    },
                    onEvent: onEvent
                )
                .frame(maxHeight: .infinity, alignment: .bottom)
            }
        }
        .contentShape(Rectangle())
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { stageWidth = $0 }
        .gesture(stageTaps, isEnabled: !isCovered && hasControls)
        .accessibilityActions {
            if hasControls {
                Button(strings.text(areControlsShown ? "hide_controls" : "show_controls")) {
                    areControlsShown.toggle()
                }
            }
        }
        .animation(.easeInOut(duration: 0.25), value: areControlsShown)
        .environment(\.colorScheme, .dark)
        // VoiceOver can't find hidden controls, and the page has no bar to leave from, so they show while it runs.
        .onChange(of: isVoiceOverEnabled, initial: true) { _, isEnabled in
            if isEnabled, hasControls { areControlsShown = true }
        }
        // A drag cut short by a card, which takes the bar away, would otherwise keep the controls up.
        .onChange(of: isCovered) { _, isCovered in
            if isCovered { scrubFraction = nil }
        }
        .task(id: HideKey(
            isShown: areControlsShown,
            touch: lastTouch,
            status: state.statusKind,
            isScrubbing: scrubFraction != nil,
            isVoiceOverEnabled: isVoiceOverEnabled
        )) {
            guard areControlsShown, scrubFraction == nil, !isVoiceOverEnabled, state.statusKind == .playing else { return }
            try? await Task.sleep(for: Self.controlsTimeout)
            guard !Task.isCancelled else { return }
            areControlsShown = false
        }
    
    }

    /// The video, its cards and its controls: everything on the stage but the progress bar.
    private var layers: some View {
        ZStack {
            if !state.isAudioOnly {
                EpisodeStageView(
                    state: state,
                    strings: strings,
                    isFullScreen: isFullScreen,
                    // VoiceOver keeps the controls up, so the captions show beside them rather than wait.
                    areCaptionsShown: !areControlsShown || isVoiceOverEnabled,
                    onEvent: onEvent
                )
            } else {
                ZStack {
                    EpisodeStageColors.background
                        .ignoresSafeArea(edges: isFullScreen ? .all : [])
                    if isCovered {
                        EpisodeStatusOverlay(state: state, strings: strings, isFullScreen: isFullScreen, onEvent: onEvent)
                    } else if !areControlsShown {
                        // The controls and the cards draw their own buttons where "Back to video" sits.
                        AudioOnlyStageContent(strings: strings) {
                            onEvent(EpisodePlayerUiEventOnAudioOnlyToggle(isEnabled: false))
                        }
                    }
                }
            }
            if isCovered {
                StageSymbolButton(
                    systemImage: "chevron.down",
                    label: strings.text(isFullScreen ? "exit_full_screen" : "minimize"),
                    action: isFullScreen ? onFullScreenToggle : onMinimize
                )
                .padding(6)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            } else if hasControls {
                if areControlsShown {
                    StageControls(
                        state: state,
                        strings: strings,
                        isFullScreen: isFullScreen,
                        shownSeconds: scrubFraction.map { $0 * state.durationSeconds } ?? state.positionSeconds,
                        onFullScreenToggle: touching(onFullScreenToggle),
                        onPanelClick: onPanelClick.map { onClick in
                            {
                                areControlsShown = false
                                onClick()
                            }
                        },
                        onMinimize: onMinimize,
                        onEvent: { event in
                            lastTouch += 1
                            onEvent(event)
                        }
                    )
                    .transition(.opacity)
                }
            }
        }
    }

    /// Why: a finger resting on the progress bar before it drags would open the menu and cancel the scrub.
    @ViewBuilder
    private func withMenu(_ content: some View) -> some View {
        if let menu {
            content.contextMenu { menu }
        } else {
            content
        }
    }

    /// A double tap on the left or right third skips (not while there is nothing to skip in); one tap anywhere shows or
    /// hides the controls.
    private var stageTaps: some Gesture {
        SpatialTapGesture(count: 2, coordinateSpace: .local)
            .onEnded { tap in
                guard let width = stageWidth, width > 0 else { return }
                if state.canSkip, tap.location.x < width / 3 {
                    lastTouch += 1
                    onEvent(EpisodePlayerUiEventOnSkipBackwardClick.shared)
                } else if state.canSkip, tap.location.x > width * 2 / 3 {
                    lastTouch += 1
                    onEvent(EpisodePlayerUiEventOnSkipForwardClick.shared)
                } else {
                    areControlsShown.toggle()
                }
            }
            .exclusively(before: TapGesture().onEnded {
                areControlsShown.toggle()
                lastTouch += 1
            })
    }

    private func touching(_ action: @escaping () -> Void) -> () -> Void {
        {
            lastTouch += 1
            action()
        }
    }

    private struct HideKey: Equatable {
        let isShown: Bool
        let touch: Int
        let status: EpisodePlayerStatusKind
        let isScrubbing: Bool
        let isVoiceOverEnabled: Bool
    }
}

/// The controls over the stage, as a video player's: minimize, subtitles and settings at the top, play with the skips
/// in the middle, the time and full screen at the bottom, above the bar the stage keeps drawing. Full screen leaves it at
/// the top instead, beside the episode's title, and adds the episodes and transcript button when there is a panel.
private struct StageControls: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let isFullScreen: Bool
    let shownSeconds: Double
    let onFullScreenToggle: () -> Void
    let onPanelClick: (() -> Void)?
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        ZStack {
            Color.black.opacity(0.5)
                .ignoresSafeArea(edges: isFullScreen ? .all : [])
                .accessibilityHidden(true)
            VStack(spacing: 0) {
                topRow
                Spacer(minLength: 0)
                bottomRow
            }
            .padding(6)
            playRow
        }
    }

    private var topRow: some View {
        HStack(spacing: 4) {
            if isFullScreen {
                StageSymbolButton(systemImage: "chevron.down", label: strings.text("exit_full_screen"), action: onFullScreenToggle)
                VStack(alignment: .leading, spacing: 0) {
                    Text(state.title)
                        .font(.headline)
                        .lineLimit(1)
                    Text(strings.fullScreenSubtitle(state))
                        .font(.footnote.weight(.medium))
                        .foregroundStyle(EpisodeStageColors.mutedText)
                        .lineLimit(1)
                }
                .foregroundStyle(EpisodeStageColors.text)
                .frame(maxWidth: .infinity, alignment: .leading)
            } else {
                StageSymbolButton(systemImage: "chevron.down", label: strings.text("minimize"), action: onMinimize)
                Spacer(minLength: 0)
            }
            StageSymbolButton(
                systemImage: state.isSubtitlesEnabled ? "captions.bubble.fill" : "captions.bubble",
                label: strings.text(state.isSubtitlesEnabled ? "subtitles_on" : "subtitles_off")
            ) {
                onEvent(EpisodePlayerUiEventOnSubtitlesToggle(isEnabled: !state.isSubtitlesEnabled))
            }
            StageSymbolButton(systemImage: "gearshape.fill", label: strings.text("settings")) {
                onEvent(EpisodePlayerUiEventOnSheetOpen(sheet: .settings))
            }
        }
    }

    private var playRow: some View {
        HStack(spacing: 32) {
            StageSymbolButton(systemImage: "gobackward.15", label: strings.text("skip_backward")) {
                onEvent(EpisodePlayerUiEventOnSkipBackwardClick.shared)
            }
            .disabled(!state.canSkip)
            EpisodePlayPauseButton(
                state: state,
                strings: strings,
                size: 56,
                background: Color(red: 17 / 255, green: 19 / 255, blue: 27 / 255).opacity(0.6),
                onEvent: onEvent
            )
            StageSymbolButton(systemImage: "goforward.15", label: strings.text("skip_forward")) {
                onEvent(EpisodePlayerUiEventOnSkipForwardClick.shared)
            }
            .disabled(!state.canSkip)
        }
    }

    private var bottomRow: some View {
        HStack(spacing: 4) {
            (Text(strings.clock(shownSeconds)).fontWeight(.semibold)
                + Text(" / \(strings.clock(state.durationSeconds))").foregroundStyle(EpisodeStageColors.mutedText))
                .font(.footnote.monospacedDigit())
                .foregroundStyle(EpisodeStageColors.text)
                .padding(.leading, 10)
                .frame(maxWidth: .infinity, alignment: .leading)
            if let onPanelClick {
                StageSymbolButton(systemImage: "list.bullet.rectangle", label: strings.text("panel"), action: onPanelClick)
            }
            // Audio only has no video to fill the screen with.
            if !state.isAudioOnly {
                StageSymbolButton(
                    systemImage: isFullScreen
                        ? "arrow.down.right.and.arrow.up.left"
                        : "arrow.up.left.and.arrow.down.right",
                    label: strings.text(isFullScreen ? "exit_full_screen" : "full_screen"),
                    action: onFullScreenToggle
                )
            }
        }
        // Clear of the bar's 24 points of touch, so a tap at a button's bottom edge doesn't seek.
        .padding(.bottom, 18)
    }
}

/// The bar on the stage's bottom edge, thin while the controls hide and with a thumb while they show; it seeks only
/// then, so a tap near the edge of the picture shows the controls instead. It follows a drag until the person lets go,
/// so the playback ticks don't pull it back. VoiceOver adjusts it as a slider in steps of 15 seconds.
private struct StageProgressBar: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let isExpanded: Bool
    let onScrub: (Double?) -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var draggedFraction: Double?
    /// False again when the drag ends or another gesture (a back swipe, the home indicator) takes it over, which
    /// doesn't end it.
    @GestureState private var isDragging = false

    var body: some View {
        let duration = max(state.durationSeconds, 1)
        let fraction = min(max(draggedFraction ?? state.positionSeconds / duration, 0), 1)
        GeometryReader { proxy in
            let width = proxy.size.width
            ZStack(alignment: .bottomLeading) {
                Rectangle()
                    .fill(Color.white.opacity(0.3))
                    .frame(height: isExpanded ? 4 : 3)
                Rectangle()
                    .fill(EpisodeStageColors.progress)
                    .frame(width: width * fraction, height: isExpanded ? 4 : 3)
                if isExpanded {
                    // Centered on the track, kept inside the stage, which clips what goes past its edges.
                    Circle()
                        .fill(EpisodeStageColors.progress)
                        .frame(width: 14, height: 14)
                        .offset(x: min(max(width * fraction - 7, 0), max(width - 14, 0)), y: 5)
                }
            }
            // Raised while the thumb shows, so the thumb fits under the track.
            .padding(.bottom, isExpanded ? 5 : 0)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .updating($isDragging) { _, isDragging, _ in isDragging = true }
                    .onChanged { drag in
                        guard width > 0 else { return }
                        let value = min(max(drag.location.x / width, 0), 1)
                        draggedFraction = value
                        onScrub(value)
                    }
                    .onEnded { drag in
                        guard width > 0 else { return }
                        let value = min(max(drag.location.x / width, 0), 1)
                        onEvent(EpisodePlayerUiEventOnSeek(positionSeconds: value * duration))
                        draggedFraction = nil
                        onScrub(nil)
                    },
                isEnabled: isExpanded
            )
        }
        .frame(height: 24)
        .onChange(of: isDragging) { _, isDragging in
            if !isDragging, draggedFraction != nil {
                draggedFraction = nil
                onScrub(nil)
            }
        }
        .onChange(of: state.episodeNumber) { _, _ in
            if draggedFraction != nil {
                draggedFraction = nil
                onScrub(nil)
            }
        }
        .onDisappear {
            if draggedFraction != nil { onScrub(nil) }
        }
        .accessibilityElement()
        .accessibilityLabel(strings.text("position"))
        .accessibilityValue(strings.format("time", strings.clock(fraction * duration), strings.clock(duration)))
        .accessibilityAdjustableAction { direction in
            let step: Double = direction == .increment ? 15 : -15
            onEvent(EpisodePlayerUiEventOnSeek(positionSeconds: min(max(fraction * duration + step, 0), duration)))
        }
    }
}

/// Audio only draws no scene, so the stage says so and offers the video back where it would be.
private struct AudioOnlyStageContent: View {
    let strings: EpisodePlayerText
    let onBackToVideo: () -> Void

    var body: some View {
        VStack(spacing: 10) {
            Image(systemName: "headphones")
                .font(.title)
                .foregroundStyle(EpisodeStageColors.progress)
                .accessibilityHidden(true)
            Text(strings.text("audio_only"))
                .font(.headline)
                .foregroundStyle(EpisodeStageColors.text)
            Button(strings.text("back_to_video"), action: onBackToVideo)
                .buttonStyle(.bordered)
                .buttonBorderShape(.capsule)
                .tint(EpisodeStageColors.text)
        }
        .padding(20)
    }
}

/// Play or pause in a circle, a spinner while the episode loads: over the stage and in a transport of real buttons.
struct EpisodePlayPauseButton: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let size: CGFloat
    let background: Color
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        let isPlaying = state.statusKind == .playing
        Button {
            onEvent(EpisodePlayerUiEventOnPlayPauseClick.shared)
        } label: {
            Group {
                if state.statusKind == .loading {
                    ProgressView()
                        .tint(.white)
                } else {
                    Image(systemName: isPlaying ? "pause.fill" : "play.fill")
                        .font(.title2)
                }
            }
            .foregroundStyle(.white)
            .frame(width: size, height: size)
            .background(background, in: Circle())
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(strings.text(isPlaying ? "pause" : "play"))
    }
}

/// A white symbol button over the stage, as big as a finger.
struct StageSymbolButton: View {
    let systemImage: String
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .font(.title3.weight(.semibold))
                .foregroundStyle(EpisodeStageColors.text)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}
