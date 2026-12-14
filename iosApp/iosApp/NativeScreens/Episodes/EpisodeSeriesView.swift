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
    /// The celebration on screen. Its own copy, since the ViewModel stops offering it once it is reported shown.
    @State private var celebration: SeriesCelebration?

    private var loaded: EpisodeSeriesUiStateLoaded? {
        model.state as? EpisodeSeriesUiStateLoaded
    }

    private var bookName: String {
        loaded?.bookName ?? ""
    }

    /// Only while the series is on screen with nothing presented over it, since the alert can't show under the
    /// player, the downloads sheet or a row's confirmation: it celebrates once they are gone.
    private var celebrationToShow: Int32? {
        isShown && !isDownloadsShown && !isRowDialogShown ? loaded?.pendingCelebrationEpisodeCount?.int32Value : nil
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
                                    Image(systemName: model.isBesideList ? "xmark" : "chevron.backward")
                                }
                                .accessibilityLabel(strings.text(model.isBesideList ? "close" : "back"))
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
            .onChange(of: celebrationToShow, initial: true) { _, episodeCount in
                guard let episodeCount, celebration == nil else { return }
                celebration = SeriesCelebration(bookName: bookName, episodeCount: Int(episodeCount))
            }
            .alert(
                celebration.map { strings.format("series_completed_title", $0.bookName) } ?? "",
                isPresented: Binding(get: { celebration != nil }, set: { if !$0 { dismissCelebration() } }),
                presenting: celebration
            ) { _ in
                Button(strings.text("series_completed_ok")) { dismissCelebration() }
            } message: { shown in
                Text(strings.seriesCompletedMessage(episodeCount: shown.episodeCount))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    private func openDownloads() {
        model.send(EpisodeSeriesUiEventOnManageDownloadsClick.shared)
        isDownloadsShown = true
    }

    /// Reports the celebration only once the person dismissed its alert, so one the system couldn't present (another
    /// sheet over the screen, a pop in progress) stays pending and shows the next time instead of being used up.
    private func dismissCelebration() {
        guard let shown = celebration else { return }
        celebration = nil
        model.send(EpisodeSeriesUiEventOnSeriesCompletedShown(episodeCount: Int32(shown.episodeCount)))
    }
}

/// The series' achievement as the dialog shows it.
private struct SeriesCelebration: Equatable {
    let bookName: String
    let episodeCount: Int
}

/// Opens the sheet of every series' downloads, from the bar or, beside the Episodes list on the Mac, the pane's header.
private struct EpisodeDownloadsButton: View {
    let strings: EpisodesText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: "arrow.down.circle")
        }
        .accessibilityLabel(strings.text("downloads"))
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

/// Keeps the episodes from stretching across a wide screen.
private let seriesMaxWidth: CGFloat = 760

private struct EpisodeSeriesContent: View {
    let state: (any EpisodeSeriesUiState)?
    let strings: EpisodesText
    let onEvent: (any EpisodeSeriesUiEvent) -> Void

    var body: some View {
        switch state {
        case let loaded as EpisodeSeriesUiStateLoaded:
            list(loaded)
        case is EpisodeSeriesUiStateFailed:
            EpisodesFailureView(strings: strings) {
                onEvent(EpisodeSeriesUiEventOnRetryClick.shared)
            }
        case is EpisodeSeriesUiStateNotPublished:
            ContentUnavailableView(strings.text("not_published"), systemImage: "play.tv")
                .background(Color(uiColor: .systemGroupedBackground))
        default:
            SkeletonPage(label: strings.text("loading"), maxWidth: seriesMaxWidth, spacing: 20) {
                SkeletonBlock(height: 170, cornerRadius: GroupedCard.cornerRadius)
                SkeletonBlock(height: 320, cornerRadius: GroupedCard.cornerRadius)
            }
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
        .groupedList()
        .readableColumn(maxWidth: seriesMaxWidth)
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
                EpisodeSeriesTile()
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

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 104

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
                onEvent: onEvent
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
            HStack(spacing: 14) {
                EpisodeTile(
                    episodeNumber: row.number,
                    progressPercent: row.progressPercent,
                    isFinished: row.isFinished,
                    isLocked: row.isLocked
                )
                .frame(width: tileWidth)
                VStack(alignment: .leading, spacing: 2) {
                    Text(strings.episodeNumber(row.number))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    Text(row.title)
                        .font(.subheadline.weight(.semibold))
                        .lineLimit(2)
                    Text(strings.rowDetails(row))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                trailingSymbol
                    .frame(width: 28)
                    .accessibilityHidden(true)
            }
            .padding(.vertical, 2)
            .contentShape(Rectangle())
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

    @ViewBuilder
    private var trailingSymbol: some View {
        if playback == .loading {
            ProgressView()
                .controlSize(.small)
        } else if playback == .playing {
            // A tap on the playing row opens the player rather than pausing it, so the row shows that it plays.
            Image(systemName: "waveform")
                .foregroundStyle(Color.accentColor)
        } else if row.isLocked {
            Image(systemName: "lock.fill")
                .foregroundStyle(.secondary)
        } else {
            Image(systemName: "play.fill")
                .foregroundStyle(Color.accentColor)
        }
    }
}
