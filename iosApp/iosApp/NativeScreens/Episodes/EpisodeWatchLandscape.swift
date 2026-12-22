import Shared
import SwiftUI

/// The tabs of the landscape panel: the series' episodes or the transcript.
enum EpisodeWatchTab: Hashable {
    case episodes
    case transcript
}

/// The episodes and the transcript under a segmented control, beside the full screen video or the audio only column.
/// The transcript tab follows the transcript being open, so the portrait page finds it as it was left.
///
/// In theater mode the panel sits in a page that scrolls as a whole, so the episodes take their full height there, and
/// only the transcript, which follows the speech, keeps a scroll of its own, `transcriptHeight` tall.
struct EpisodeWatchTabsPanel: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void
    var transcriptHeight: CGFloat? = nil
    var isTranscriptScrollEnabled = true

    private var tab: Binding<EpisodeWatchTab> {
        Binding(
            get: { state.isTranscriptOpen ? .transcript : .episodes },
            set: { tab in
                onEvent(
                    tab == .transcript
                        ? EpisodePlayerUiEventOnTranscriptOpen.shared
                        : EpisodePlayerUiEventOnTranscriptClose.shared
                )
            }
        )
    }

    var body: some View {
        VStack(spacing: 8) {
            Picker(strings.text("panel"), selection: tab) {
                Text(strings.text("episodes")).tag(EpisodeWatchTab.episodes)
                Text(strings.text("transcript")).tag(EpisodeWatchTab.transcript)
            }
            .pickerStyle(.segmented)
            .labelsHidden()
            .padding(.horizontal, 8)
            if state.isTranscriptOpen {
                EpisodeTranscriptList(
                    lines: state.transcript,
                    currentLineNumber: state.currentLineNumber?.int32Value,
                    strings: strings,
                    onEvent: onEvent
                )
                .scrollDisabled(!isTranscriptScrollEnabled)
                .frame(height: transcriptHeight)
                .padding(.horizontal, 8)
            } else if transcriptHeight != nil {
                episodeList
            } else {
                ScrollView { episodeList }
            }
        }
        .padding(.top, 8)
    }

    private var episodeList: some View {
        EpisodeWatchEpisodeList(state: state, strings: strings, thumbnailWidth: 96, onEvent: onEvent)
            .padding(.horizontal, 4)
    }
}

/// The video on the whole screen. Its panel button slides the episodes and the transcript in over the trailing 40%,
/// on a glass that keeps the video in view; a tap on the video or the close button takes it away.
struct EpisodeWatchFullScreen: View {
    private static let panelFraction: CGFloat = 0.4
    /// Narrower than this, a row's thumbnail and download leave its title no room (an iPad in Split View, a small Mac
    /// window).
    private static let panelMinWidth: CGFloat = 300

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    /// The episodes and the transcript beside the video, which a key opens and closes too.
    @Binding var isPanelOpen: Bool

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .trailing) {
                EpisodeWatchStage(
                    state: state,
                    strings: strings,
                    isFullScreen: true,
                    onFullScreenToggle: onFullScreenToggle,
                    onPanelClick: { isPanelOpen = true },
                    onMinimize: onFullScreenToggle,
                    onEvent: onEvent
                )
                if isPanelOpen {
                    // A tap on the video closes the panel, at once and over a card too, rather than reaching the stage.
                    Color.clear
                        .contentShape(Rectangle())
                        .onTapGesture { isPanelOpen = false }
                        .accessibilityHidden(true)
                    panel
                        .frame(width: min(max(proxy.size.width * Self.panelFraction, Self.panelMinWidth), proxy.size.width))
                        .transition(.move(edge: .trailing))
                }
            }
        }
        .background(EpisodeStageColors.background.ignoresSafeArea())
        .animation(.easeInOut(duration: 0.25), value: isPanelOpen)
    }

    private var panel: some View {
        VStack(spacing: 0) {
            HStack {
                Spacer()
                Button {
                    isPanelOpen = false
                } label: {
                    Image(systemName: "xmark")
                        .font(.body.weight(.semibold))
                        .frame(width: 44, height: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("close_panel"))
            }
            EpisodeWatchTabsPanel(state: state, strings: strings, onEvent: onEvent)
        }
        .padding(.trailing, 4)
        .background(.regularMaterial)
        .environment(\.colorScheme, .dark)
        .accessibilityAddTraits(.isModal)
    }
}

/// Audio only on an iPhone on its side: there is no video to fill the screen with, so the episode's cover, title and
/// controls sit on the leading side and the episodes and the transcript beside them.
struct EpisodeWatchAudioLandscape: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 16) {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(alignment: .top, spacing: 12) {
                        cover
                        VStack(alignment: .leading, spacing: 2) {
                            Text(state.title)
                                .font(.system(.title3, design: .serif).weight(.semibold))
                                .lineLimit(2)
                                .accessibilityAddTraits(.isHeader)
                            Text(strings.watchDetails(state))
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                                .lineLimit(2)
                        }
                        Spacer(minLength: 0)
                        Button(action: onMinimize) {
                            Image(systemName: "chevron.down")
                                .font(.body.weight(.semibold))
                                .frame(width: 44, height: 44)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(strings.text("minimize"))
                    }
                    if state.isShowingStatusOverlay {
                        EpisodeStatusOverlay(state: state, strings: strings, isFullScreen: false, onEvent: onEvent)
                            .frame(height: 180)
                            .background(EpisodeStageColors.background)
                            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                            .environment(\.colorScheme, .dark)
                    } else {
                        EpisodeProgressSlider(state: state, strings: strings, onEvent: onEvent)
                        EpisodeWatchTransport(state: state, strings: strings, onEvent: onEvent)
                    }
                    EpisodeWatchActions(state: state, strings: strings, onEvent: onEvent, isTranscriptBeside: true, isBackToVideoShown: true)
                    EpisodeWatchParts(state: state, strings: strings, onEvent: onEvent)
                }
                .padding(.vertical, 12)
            }
            .frame(maxWidth: .infinity)
            EpisodeWatchTabsPanel(state: state, strings: strings, onEvent: onEvent)
                .frame(maxWidth: .infinity)
        }
        .padding(.horizontal, 16)
    }

    private var cover: some View {
        EpisodeTile(
            episodeNumber: state.episodeNumber,
            progressPercent: 0,
            isFinished: false,
            isLocked: false,
            imageUrl: state.episodes.first { $0.number == state.episodeNumber }?.thumbnailUrl
        )
        .frame(width: 128)
        .accessibilityHidden(true)
    }
}

/// The transport as real buttons, where the stage carries none: subtitles, back, play in the tint, forward and the
/// settings, small enough for half a phone on its side with large text too.
struct EpisodeWatchTransport: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        return HStack(spacing: 4) {
            symbolButton(
                state.isSubtitlesEnabled ? "captions.bubble.fill" : "captions.bubble",
                label: strings.text(state.isSubtitlesEnabled ? "subtitles_on" : "subtitles_off")
            ) {
                onEvent(EpisodePlayerUiEventOnSubtitlesToggle(isEnabled: !state.isSubtitlesEnabled))
            }
            Spacer(minLength: 0)
            symbolButton("gobackward.10", label: strings.text("skip_backward")) {
                onEvent(EpisodePlayerUiEventOnSkipBackwardClick.shared)
            }
            .disabled(!state.canSkip)
            EpisodePlayPauseButton(state: state, strings: strings, size: 60, background: .accentColor, onEvent: onEvent)
            symbolButton("goforward.10", label: strings.text("skip_forward")) {
                onEvent(EpisodePlayerUiEventOnSkipForwardClick.shared)
            }
            .disabled(!state.canSkip)
            Spacer(minLength: 0)
            // The stage's own controls, autoplay's switch among them, don't show where this row stands in for them.
            Toggle(
                strings.text("autoplay"),
                isOn: Binding(
                    get: { state.isAutoPlayNextEnabled },
                    set: { onEvent(EpisodePlayerUiEventOnAutoPlayNextToggle(isEnabled: $0)) }
                )
            )
            .labelsHidden()
            .toggleStyle(.switch)
            .fixedSize()
            symbolButton("gearshape", label: strings.text("settings")) {
                onEvent(EpisodePlayerUiEventOnSheetOpen(sheet: .settings))
            }
        }
    }

    private func symbolButton(_ systemImage: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .font(.title3)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}
