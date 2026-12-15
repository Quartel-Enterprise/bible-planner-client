import Shared
import SwiftUI

/// An open iPhone Duo on its side: the stage and the episode on one side of the fold and the tabs on the other, so
/// nothing lies across it. The fold runs down the middle of the window.
struct EpisodeWatchDuoSplit: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let fold: ReaderFold
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        GeometryReader { proxy in
            let frame = proxy.frame(in: .global)
            // Where the fold's middle falls in this view, which may not start at the window's edge.
            let foldMiddle = fold.windowSize.width / 2 - frame.minX
            let leadingWidth = max(foldMiddle - ReaderFold.height / 2, 0)
            HStack(spacing: ReaderFold.height) {
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        EpisodeWatchStageSlot(
                            state: state,
                            strings: strings,
                            onFullScreenToggle: onFullScreenToggle,
                            onMinimize: onMinimize,
                            onEvent: onEvent
                        )
                        VStack(alignment: .leading, spacing: 16) {
                            EpisodeWatchDetails(state: state, strings: strings)
                            EpisodeWatchActions(
                                state: state,
                                strings: strings,
                                onEvent: onEvent,
                                isTranscriptBeside: true
                            )
                        }
                        .padding(.horizontal, 16)
                    }
                    .padding(.bottom, 16)
                }
                .frame(width: leadingWidth)
                EpisodeWatchTabsPanel(state: state, strings: strings, onEvent: onEvent)
                    .frame(maxWidth: .infinity)
            }
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }
}

/// An open iPhone Duo held upright: one column whose fold, across the middle, falls on the episode's title, which
/// nothing touches; the capsules and the series start under it.
struct EpisodeWatchDuoPortrait: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let fold: ReaderFold
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        GeometryReader { proxy in
            let foldRange = fold.range(in: proxy.frame(in: .global))
            VStack(spacing: 0) {
                VStack(alignment: .leading, spacing: 0) {
                    EpisodeWatchStageSlot(
                        state: state,
                        strings: strings,
                        onFullScreenToggle: onFullScreenToggle,
                        onMinimize: onMinimize,
                        onEvent: onEvent
                    )
                    Spacer(minLength: 0)
                    EpisodeWatchDetails(state: state, strings: strings)
                        .padding(.horizontal, 16)
                        .padding(.bottom, 8)
                }
                // Down to just past the fold, so the title, at its bottom, is what lies across it.
                .frame(height: foldRange.map { $0.upperBound + 8 })
                if state.isTranscriptOpen {
                    EpisodeWatchTranscriptPanel(state: state, strings: strings, onEvent: onEvent)
                } else {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 16) {
                            EpisodeWatchActions(state: state, strings: strings, onEvent: onEvent)
                            EpisodeWatchSeriesCard(state: state, strings: strings, onEvent: onEvent)
                        }
                        .padding(16)
                    }
                }
            }
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }
}

/// A half folded iPhone Duo: the half that stands shows only the video, and the half lying flat holds what is touched:
/// the bar and real buttons, which leave the video, the capsules and the tabs.
struct EpisodeWatchDuoHalfFolded: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let fold: ReaderFold
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        GeometryReader { proxy in
            let foldRange = fold.range(in: proxy.frame(in: .global))
            VStack(spacing: 0) {
                ZStack(alignment: .topLeading) {
                    EpisodeStageColors.background
                    EpisodeWatchStageSlot(
                        state: state,
                        strings: strings,
                        onFullScreenToggle: onFullScreenToggle,
                        onMinimize: onMinimize,
                        onEvent: onEvent,
                        hasControls: false
                    )
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    // The stage has no controls here, so the way out of the player stays over it.
                    if !state.isShowingStatusOverlay {
                        StageSymbolButton(systemImage: "chevron.down", label: strings.text("minimize"), action: onMinimize)
                            .padding(6)
                            .environment(\.colorScheme, .dark)
                    }
                }
                .frame(height: foldRange?.lowerBound)
                Color.clear
                    .frame(height: foldRange == nil ? 0 : ReaderFold.height)
                VStack(alignment: .leading, spacing: 8) {
                    EpisodeWatchDetails(state: state, strings: strings)
                    EpisodeProgressSlider(state: state, strings: strings, onEvent: onEvent)
                    EpisodeWatchTransport(state: state, strings: strings, onEvent: onEvent)
                    EpisodeWatchActions(state: state, strings: strings, onEvent: onEvent, isTranscriptBeside: true)
                }
                .padding(.horizontal, 16)
                EpisodeWatchTabsPanel(state: state, strings: strings, onEvent: onEvent)
            }
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }
}
