import Shared
import SwiftUI

/// A book's series: how much of it was heard, the button that continues it, and its episodes by part.
struct EpisodeSeriesView: View {
    let model: EpisodeSeriesScreenModel
    @State private var localization = NativeLocalization.current()

    /// On the Mac a series beside the Episodes list leaves the window's toolbar to the list and draws its own header.
    private var showsBarItems: Bool {
        #if os(macOS)
        !model.isBesideList
        #else
        true
        #endif
    }

    @State private var isDownloadsShown = false
    @State private var isShown = false
    @State private var isRowDialogShown = false

    private var loaded: EpisodeSeriesUiStateLoaded? {
        model.state as? EpisodeSeriesUiStateLoaded
    }

    private var bookName: String {
        loaded?.bookName ?? ""
    }

    /// Only while the series is on screen with nothing presented over it, since the alert can't show under the
    /// player, the downloads sheet or a row's confirmation: it celebrates once they are gone.
    private var celebrationToShow: SeriesCelebration? {
        guard isShown, !isDownloadsShown, !isRowDialogShown, let count = loaded?.pendingCelebrationEpisodeCount else {
            return nil
        }
        return SeriesCelebration(bookName: bookName, episodeCount: Int(count.int32Value))
    }

    var body: some View {
        let strings = EpisodesText(localization: localization)
        EpisodeSeriesContent(state: model.state, strings: strings, onEvent: model.send)
            .environment(\.isEpisodeRowDialogShown, $isRowDialogShown)
            #if os(macOS)
            // While the series loads too, so it can always be closed.
            .safeAreaInset(edge: .top, spacing: 0) {
                if model.isBesideList {
                    EpisodeSeriesPaneHeader(
                        title: bookName,
                        strings: strings,
                        onDownloads: loaded?.downloads == nil ? nil : openDownloads,
                        onClose: model.leave
                    )
                }
            }
            #endif
            .pageBar { bar in
                bar
                    .navigationTitle(bookName)
                    .inlineNavigationTitle()
                    .toolbar {
                        if showsBarItems {
                            ToolbarItem(placement: .leadingBar) {
                                Button(action: model.leave) {
                                    // Labels, not images: the Mac's overflow menu shows their texts.
                                    Label(
                                        strings.text(model.isBesideList ? "close" : "back"),
                                        systemImage: model.isBesideList ? "xmark" : "chevron.backward"
                                    )
                                }
                            }
                            if loaded?.downloads != nil {
                                ToolbarItem(placement: .trailingBar) {
                                    EpisodeDownloadsButton(strings: strings, action: openDownloads)
                                }
                            }
                        }
                    }
            }
            .sheet(isPresented: $isDownloadsShown) {
                if let downloads = loaded?.downloads {
                    EpisodeDownloadsSheet(downloads: downloads, strings: strings, onEvent: model.send) {
                        isDownloadsShown = false
                    }
                }
            }
            // A sheet left without its downloads (the series reloading) would be empty, with no way to close it.
            .onChange(of: loaded?.downloads == nil) { _, isGone in
                if isGone { isDownloadsShown = false }
            }
            .reportsShown { isShown = $0 }
            .seriesCompletedAlert(toShow: celebrationToShow, strings: strings) { episodeCount in
                model.send(EpisodeSeriesUiEventOnSeriesCompletedShown(episodeCount: Int32(episodeCount)))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    private func openDownloads() {
        model.send(EpisodeSeriesUiEventOnManageDownloadsClick.shared)
        isDownloadsShown = true
    }

}

/// Opens the sheet of every series' downloads, from the bar or, beside the Episodes list on the Mac, the pane's header.
private struct EpisodeDownloadsButton: View {
    let strings: EpisodesText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Label(strings.text("downloads"), systemImage: "arrow.down.circle")
        }
        .help(strings.text("downloads"))
    }
}

#if os(macOS)
/// The series' header beside the Episodes list on the Mac, where the window's toolbar stays the list's.
private struct EpisodeSeriesPaneHeader: View {
    let title: String
    let strings: EpisodesText
    /// Nil where the platform keeps no downloads, or while the series loads.
    let onDownloads: (() -> Void)?
    let onClose: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Text(title)
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 8)
            if let onDownloads {
                EpisodeDownloadsButton(strings: strings, action: onDownloads)
                    .labelStyle(.iconOnly)
            }
            Button(action: onClose) {
                Image(systemName: "xmark")
            }
            .accessibilityLabel(strings.text("close"))
        }
        .buttonStyle(.borderless)
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(.bar)
    }
}
#endif

private struct EpisodeSeriesContent: View {
    let state: (any EpisodeSeriesUiState)?
    let strings: EpisodesText
    let onEvent: (any EpisodeSeriesUiEvent) -> Void

    var body: some View {
        switch state {
        case let loaded as EpisodeSeriesUiStateLoaded:
            list(loaded)
        case let failed as EpisodeSeriesUiStateFailed:
            EpisodesFailureView(strings: strings, isAppCheckRejected: failed.isAppCheckRejected, cause: failed.cause) {
                onEvent(EpisodeSeriesUiEventOnRetryClick.shared)
            }
        case is EpisodeSeriesUiStateNotPublished:
            ContentUnavailableView(strings.text("not_published"), systemImage: "play.tv")
                .background(Color(uiColor: .systemGroupedBackground))
        default:
            EpisodeSeriesSkeleton(label: strings.text("loading"))
        }
    }

    private func list(_ state: EpisodeSeriesUiStateLoaded) -> some View {
        List {
            Section {
                EpisodeSeriesHeader(state: state, strings: strings) {
                    onEvent(EpisodeSeriesUiEventOnContinueClick.shared)
                }
            }
            ForEach(Array(state.parts.enumerated()), id: \.offset) { _, part in
                Section(strings.partTitle(part.title)) {
                    ForEach(part.rows, id: \.number) { row in
                        EpisodeRow(row: row, strings: strings, onEvent: onEvent)
                    }
                }
            }
        }
        .scrollsCovers()
        .groupedList()
        .readableColumn(maxWidth: episodesMaxWidth)
    }
}

/// The series' count of episodes, how much of it was heard, and the button that continues it, the screen's one filled
/// control.
private struct EpisodeSeriesHeader: View {
    let state: EpisodeSeriesUiStateLoaded
    let strings: EpisodesText
    let onContinue: () -> Void

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 132

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 16) {
                EpisodeSeriesTile(
                    imageUrl: state.coverUrl,
                    movingCover: state.areCoverAnimationsEnabled ? state.bookId : nil
                )
                .frame(width: tileWidth)
                VStack(alignment: .leading, spacing: 4) {
                    Text(strings.episodesCount(state.episodeCount))
                        .font(.headline)
                    Text(strings.progress(listened: state.listenedCount, total: state.episodeCount, percent: state.percent))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                    if state.isCompleted {
                        EpisodeSeriesCompletedBadge(title: strings.text("series_completed"))
                            .padding(.top, 2)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .accessibilityElement(children: .combine)
            ProgressView(value: Double(state.percent), total: 100)
                .tint(.accentColor)
                .accessibilityHidden(true)
            if let continueAction = state.continueAction {
                Button(action: onContinue) {
                    Label(
                        strings.continueLabel(kind: continueAction.kind, episodeNumber: continueAction.episodeNumber),
                        systemImage: "play.fill"
                    )
                    .labelStyle(.rowButton)
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
            }
        }
        .padding(.vertical, 4)
    }
}

/// An episode: its tile, number, title, chapters and length, and what a tap does (play and open the player, or open
/// the paywall).
private struct EpisodeRow: View {
    let row: EpisodeRowUiModel
    let strings: EpisodesText
    let onEvent: (any EpisodeSeriesUiEvent) -> Void

    private var playback: EpisodeRowPlaybackKind {
        EpisodeRowPlaybackKind(row.playback)
    }

    var body: some View {
        // The download control is a button of its own beside the row's, so VoiceOver reaches both.
        HStack(spacing: 8) {
            playButton
            EpisodeRowDownloadControl(
                episodeNumber: row.number,
                download: row.download,
                strings: strings,
                onDownload: { onEvent(EpisodeSeriesUiEventOnDownloadClick(episodeNumber: row.number)) },
                onCancel: { onEvent(EpisodeSeriesUiEventOnCancelDownloadClick(episodeNumber: row.number)) },
                onRemove: { onEvent(EpisodeSeriesUiEventOnDeleteDownloadClick(episodeNumber: row.number)) }
            )
        }
        // The episode on the player is marked in the list, playing or paused.
        .listRowBackground(playback == .idle ? nil : Color.accentColor.opacity(0.12))
    }

    private func action() {
        onEvent(EpisodeSeriesUiEventOnEpisodeClick(episodeNumber: row.number))
    }

    private func toggleListened() {
        onEvent(EpisodeSeriesUiEventOnListenedToggle(episodeNumber: row.number, isListened: !row.isFinished))
    }

    private var playButton: some View {
        Button(action: action) {
            EpisodeRowLabel(row: row, caption: strings.episodeNumber(row.number), strings: strings)
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(strings.episodeNumber(row.number)), \(row.title)")
        .accessibilityValue(strings.rowState(row))
        .accessibilityHint(strings.rowDetails(row))
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
        .accessibilityAction(named: strings.listenedToggleLabel(isFinished: row.isFinished)) { toggleListened() }
        // A long-press on iOS, a secondary click on macOS.
        .contextMenu {
            Button(action: toggleListened) {
                Label(
                    strings.listenedToggleLabel(isFinished: row.isFinished),
                    systemImage: row.isFinished ? "circle.dashed" : "checkmark.circle"
                )
            }
        }
    }
}
