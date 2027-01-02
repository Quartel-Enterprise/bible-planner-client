import Shared
import SwiftUI

/// The watch page's stage: the episode's picture with its controls over it. One tap shows or hides them, and they hide
/// by themselves a moment after the last touch while it plays (not under VoiceOver, which offers to show and hide them);
/// a double tap on the left or right third skips 10 seconds, and each further quick tap there 10 more, as a video app
/// does. A card over the stage (loading, a failure, the end) brings its own buttons, so the controls and the bar step
/// aside, while the way out of the player, or of full screen, stays.
///
/// `onPanelClick` adds the episodes and transcript button over a full screen stage. Without `hasControls` (the top half of
/// a half folded iPhone Duo, whose controls are real buttons on the bottom half) the stage only shows the episode.
struct EpisodeWatchStage: View {
    private static let controlsTimeout: Swift.Duration = .seconds(3)
    /// How long after a tap a second one on the same side counts as a double tap.
    private static let doubleTapWindow: TimeInterval = 0.35
    private static let skipSeconds = 10
    private static let skipFeedbackDuration: Swift.Duration = .milliseconds(700)
    private static let autoPlayFeedbackDuration: Swift.Duration = .milliseconds(1500)

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let isFullScreen: Bool
    let onFullScreenToggle: () -> Void
    /// Turns theater mode on or off; nil hides its button, where the page has one column or no video to widen.
    var onTheaterModeToggle: (() -> Void)? = nil
    var onPanelClick: (() -> Void)? = nil
    var hasControls = true
    /// The video's menu, opened by a right-click or a long press anywhere on the stage but its progress bar.
    var menu: EpisodeStageMenu? = nil
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var areControlsShown = false
    /// Where a drag of the bar is, shown as the time until the person lets go.
    @State private var scrubFraction: Double?
    /// Bumped on every touch of the controls, so the timer that hides them starts over.
    @State private var lastTouch = 0
    /// The width the double tap's thirds are measured on.
    @State private var stageWidth: CGFloat?
    /// The last tap on the stage, which a second one on the same side soon after turns into a skip.
    @State private var lastTap: StageTap?
    /// The seconds the taps in a row skipped, shown on their side until they stop.
    @State private var skipFeedback: SkipFeedback?
    /// "Autoplay is on" or "off", shown over the picture a moment after the switch is flipped.
    @State private var autoPlayFeedback: AutoPlayFeedback?
    /// Set for a moment after a tap on a side third, so a second tap there skips rather than pressing the previous or
    /// next button the first tap brought up under the finger.
    @State private var pendingSideTap: Int?
    @Environment(\.keySkipRun) private var keySkipRun
    @Environment(\.accessibilityVoiceOverEnabled) private var isVoiceOverEnabled

    private var isCovered: Bool {
        state.isShowingStatusOverlay
    }

    var body: some View {
        ZStack {
            withMenu(layers)
            // Full screen shows the bar only with the controls or while a key skips, lifted off the screen's edge, as a
            // video app does.
            if !isCovered, hasControls, !isFullScreen || areControlsShown || keySkipRun != nil {
                StageProgressBar(
                    state: state,
                    strings: strings,
                    isExpanded: areControlsShown,
                    hasRoomBelow: isFullScreen,
                    onScrub: { fraction in
                        scrubFraction = fraction
                        lastTouch += 1
                    },
                    onEvent: onEvent
                )
                .padding(.horizontal, isFullScreen ? Self.fullScreenBarInset : 0)
                .padding(.bottom, isFullScreen ? Self.fullScreenBarInset : 0)
                .frame(maxHeight: .infinity, alignment: .bottom)
                .transition(.opacity)
            }
            if let skipFeedback {
                SkipFeedbackLabel(feedback: skipFeedback)
                    .transition(.opacity)
            }
            if let autoPlayFeedback {
                Text(strings.text(autoPlayFeedback.isEnabled ? "autoplay_on" : "autoplay_off"))
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(EpisodeStageColors.text)
                    .shadow(color: .black.opacity(0.6), radius: 4)
                    .frame(maxHeight: .infinity, alignment: .top)
                    .padding(.top, isFullScreen ? 76 : 60)
                    .allowsHitTesting(false)
                    .transition(.opacity)
                    .id(autoPlayFeedback.id)
            }
        }
        .contentShape(Rectangle())
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { stageWidth = $0 }
        // A single tap only: a double tap's recognizer over the controls kept their buttons from ever firing.
        .gesture(stageTap, isEnabled: !isCovered && hasControls)
        .task(id: pendingSideTap) {
            guard pendingSideTap != nil else { return }
            try? await Task.sleep(for: .seconds(Self.doubleTapWindow))
            guard !Task.isCancelled else { return }
            pendingSideTap = nil
        }
        .task(id: skipFeedback?.id) {
            guard skipFeedback != nil else { return }
            try? await Task.sleep(for: Self.skipFeedbackDuration)
            guard !Task.isCancelled else { return }
            skipFeedback = nil
        }
        .task(id: autoPlayFeedback?.id) {
            guard autoPlayFeedback != nil else { return }
            try? await Task.sleep(for: Self.autoPlayFeedbackDuration)
            guard !Task.isCancelled else { return }
            autoPlayFeedback = nil
        }
        .onChange(of: keySkipRun) { _, run in
            if run != nil { lastTouch += 1 }
        }
        .accessibilityActions {
            if hasControls {
                Button(strings.text(areControlsShown ? "hide_controls" : "show_controls")) {
                    areControlsShown.toggle()
                }
            }
        }
        .animation(.easeInOut(duration: 0.25), value: areControlsShown)
        .animation(.easeInOut(duration: 0.2), value: skipFeedback?.id)
        .animation(.easeInOut(duration: 0.2), value: keySkipRun == nil)
        .animation(.easeInOut(duration: 0.2), value: autoPlayFeedback?.id)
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
                        onTheaterModeToggle: onTheaterModeToggle.map(touching),
                        onPanelClick: onPanelClick.map { onClick in
                            {
                                areControlsShown = false
                                onClick()
                            }
                        },
                        onMinimize: onMinimize,
                        onAutoPlayToggle: {
                            lastTouch += 1
                            let isEnabled = !state.isAutoPlayNextEnabled
                            autoPlayFeedback = AutoPlayFeedback(isEnabled: isEnabled, id: (autoPlayFeedback?.id ?? 0) + 1)
                            onEvent(EpisodePlayerUiEventOnAutoPlayNextToggle(isEnabled: isEnabled))
                        },
                        onEvent: { event in
                            lastTouch += 1
                            onEvent(event)
                        }
                    )
                    .transition(.opacity)
                    .allowsHitTesting(pendingSideTap == nil)
                }
            }
        }
    }

    /// Why: a finger resting on the progress bar before it drags would open the menu and cancel the scrub.
    @ViewBuilder
    private func withMenu(_ content: some View) -> some View {
        if let menu {
            content.contextMenu { menu.equatable() }
        } else {
            content
        }
    }

    /// One tap anywhere shows or hides the controls; a second one soon after on the left or right third takes the first
    /// one back and skips instead (not while there is nothing to skip in), and every further quick tap there skips again.
    private var stageTap: some Gesture {
        SpatialTapGesture(coordinateSpace: .local)
            .onEnded { tap in
                let now = Date()
                let side = stageWidth.flatMap { width in SkipSide(x: tap.location.x, width: width) }
                if let lastTap, let side, side == lastTap.side, state.canSkip,
                   now.timeIntervalSince(lastTap.date) < Self.doubleTapWindow {
                    areControlsShown = lastTap.wereControlsShown
                    self.lastTap = StageTap(date: now, side: side, wereControlsShown: lastTap.wereControlsShown)
                    // The run of taps goes on, so the controls keep leaving the next tap to the stage.
                    pendingSideTap = (pendingSideTap ?? 0) + 1
                    skip(side)
                } else {
                    self.lastTap = StageTap(date: now, side: side, wereControlsShown: areControlsShown)
                    areControlsShown.toggle()
                    lastTouch += 1
                    if side != nil, state.canSkip { pendingSideTap = (pendingSideTap ?? 0) + 1 }
                }
            }
    }

    /// The seconds the skips in a row to one side add up to.
    private func skip(_ side: SkipSide) {
        let previous = skipFeedback.flatMap { $0.side == side ? $0.seconds : nil } ?? 0
        lastTouch += 1
        skipFeedback = SkipFeedback(side: side, seconds: previous + Self.skipSeconds, id: (skipFeedback?.id ?? 0) + 1)
        switch side {
        case .backward: onEvent(EpisodePlayerUiEventOnSkipBackwardClick.shared)
        case .forward: onEvent(EpisodePlayerUiEventOnSkipForwardClick.shared)
        }
    }

    private func touching(_ action: @escaping () -> Void) -> () -> Void {
        {
            lastTouch += 1
            action()
        }
    }

    private static let fullScreenBarInset: CGFloat = 16

    private struct StageTap {
        let date: Date
        let side: SkipSide?
        let wereControlsShown: Bool
    }

    private struct AutoPlayFeedback: Equatable {
        let isEnabled: Bool
        let id: Int
    }

    private struct HideKey: Equatable {
        let isShown: Bool
        let touch: Int
        let status: EpisodePlayerStatusKind
        let isScrubbing: Bool
        let isVoiceOverEnabled: Bool
    }
}

/// The controls over the stage, as a video player's: minimize, autoplay, subtitles and settings at the top, play between
/// the previous and next episodes in the middle, the time and full screen at the bottom, above the bar the stage keeps
/// drawing. Full screen leaves it at the top instead, beside the episode's title, and adds the episodes and transcript
/// button when there is a panel.
private struct StageControls: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let isFullScreen: Bool
    let shownSeconds: Double
    let onFullScreenToggle: () -> Void
    let onTheaterModeToggle: (() -> Void)?
    let onPanelClick: (() -> Void)?
    let onMinimize: () -> Void
    let onAutoPlayToggle: () -> Void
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
            AutoPlaySwitch(
                isOn: state.isAutoPlayNextEnabled,
                label: strings.text("autoplay"),
                value: strings.text(state.isAutoPlayNextEnabled ? "autoplay_on" : "autoplay_off"),
                action: onAutoPlayToggle
            )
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
            StageCircleButton(systemImage: "backward.end.fill", label: strings.text("previous_episode")) {
                onEvent(EpisodePlayerUiEventOnPreviousEpisodeClick.shared)
            }
            // Greyed on the series' first episode, as a playlist's previous button is.
            .disabled(!state.hasPreviousEpisode)
            EpisodePlayPauseButton(
                state: state,
                strings: strings,
                size: 56,
                background: EpisodeStageColors.buttonSurface.opacity(0.6),
                onEvent: onEvent
            )
            StageCircleButton(systemImage: "forward.end.fill", label: strings.text("next_episode")) {
                onEvent(EpisodePlayerUiEventOnNextEpisodeClick.shared)
            }
            .disabled(state.nextEpisode == nil)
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
            if let onTheaterModeToggle {
                StageSymbolButton(
                    systemImage: state.theaterModeSymbol,
                    label: strings.text(state.theaterModeLabelKey),
                    action: onTheaterModeToggle
                )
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
        // Clear of the bar's 24 points of touch, so a tap at a button's bottom edge doesn't seek; full screen lifts the bar.
        .padding(.bottom, isFullScreen ? 44 : 18)
    }
}

/// The bar on the stage's bottom edge, thin while the controls hide and with a thumb while they show; it seeks only
/// then, so a tap near the edge of the picture shows the controls instead. It follows a drag until the person lets go,
/// so the playback ticks don't pull it back. A key's skip shows its seconds in the thumb's place. VoiceOver adjusts it as a slider in steps of 10 seconds.
private struct StageProgressBar: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let isExpanded: Bool
    /// Whether the bar is lifted off the stage's edge, which clips what goes past it.
    let hasRoomBelow: Bool
    let onScrub: (Double?) -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var draggedFraction: Double?
    /// False again when the drag ends or another gesture (a back swipe, the home indicator) takes it over, which
    /// doesn't end it.
    @GestureState private var isDragging = false
    @Environment(\.keySkipRun) private var keySkipRun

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
        .overlay {
            if let keySkipRun {
                KeySkipBubble(
                    run: keySkipRun,
                    fraction: fraction,
                    lineY: isExpanded ? 17 : 22,
                    isCutBelow: !hasRoomBelow
                )
            }
        }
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
            let step: Double = direction == .increment ? 10 : -10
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
            EpisodeAudioOnlySymbol()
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

/// The left or right third of the stage, where a double tap skips back or forward.
enum SkipSide: Equatable {
    case backward
    case forward

    init?(x: CGFloat, width: CGFloat) {
        guard width > 0 else { return nil }
        if x < width / 3 {
            self = .backward
        } else if x > width * 2 / 3 {
            self = .forward
        } else {
            return nil
        }
    }
}

struct SkipFeedback: Equatable {
    let side: SkipSide
    let seconds: Int
    let id: Int
}

/// "« -10" or "+10 »" on the side a double tap skipped, as a video app shows it.
private struct SkipFeedbackLabel: View {
    let feedback: SkipFeedback

    var body: some View {
        let isForward = feedback.side == .forward
        GeometryReader { proxy in
            HStack(spacing: 6) {
                if !isForward {
                    Image(systemName: "chevron.backward.2")
                }
                Text(isForward ? "+\(feedback.seconds)" : "-\(feedback.seconds)")
                    .monospacedDigit()
                if isForward {
                    Image(systemName: "chevron.forward.2")
                }
            }
            .font(.title3.weight(.bold))
            .foregroundStyle(EpisodeStageColors.text)
            .shadow(color: .black.opacity(0.6), radius: 4)
            // In the middle of the third that was tapped.
            .position(x: proxy.size.width * (isForward ? 5 : 1) / 6, y: proxy.size.height / 2)
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// Autoplay as a video app's switch at the top of the stage: a track with a knob that plays when it is on.
private struct AutoPlaySwitch: View {
    let isOn: Bool
    let label: String
    let value: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            ZStack(alignment: isOn ? .trailing : .leading) {
                Capsule()
                    .fill(Color.white.opacity(isOn ? 0.55 : 0.3))
                    .frame(width: 40, height: 16)
                Image(systemName: isOn ? "play.fill" : "pause.fill")
                    .font(.system(size: 10, weight: .bold))
                    .foregroundStyle(isOn ? Color.black : Color.white)
                    .frame(width: 24, height: 24)
                    .background(isOn ? Color.white : Color(white: 0.35), in: Circle())
            }
            .frame(width: 44, height: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityValue(value)
        .accessibilityAddTraits(.isToggle)
    }
}

/// A white symbol in a dark circle over the stage, greyed while it can't be pressed, as a video app's previous and next.
private struct StageCircleButton: View {
    let systemImage: String
    let label: String
    let action: () -> Void

    @Environment(\.isEnabled) private var isEnabled

    var body: some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .font(.title3)
                .foregroundStyle(EpisodeStageColors.text.opacity(isEnabled ? 1 : 0.4))
                .frame(width: 44, height: 44)
                .background(EpisodeStageColors.buttonSurface.opacity(0.45), in: Circle())
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}
