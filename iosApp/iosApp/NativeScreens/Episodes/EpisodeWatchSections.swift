import Shared
import SwiftUI

/// The episode's title in serif, what it covers and how long it lasts, under the stage.
struct EpisodeWatchDetails: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(state.title)
                .font(.system(.title2, design: .serif).weight(.semibold))
                .accessibilityAddTraits(.isHeader)
            Text(strings.watchDetails(state))
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// The episode's actions as capsules: the download, the transcript and sharing as symbols, as the design draws them on
/// a phone, and marking it completed in words. Sharing hands the episode's link, Pro or not, to the system's share sheet
/// (the Mac's share picker), without the position: the stage's menu copies the link at this moment. They wrap onto a
/// second line rather than shrink when the text is large. The thumbs sit at the end of the first line, as YouTube places
/// them.
struct EpisodeWatchActions: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void
    /// Where the transcript is a tab beside the page rather than a panel under the stage.
    var isTranscriptBeside = false
    /// The audio only landscape, which has no stage to offer the video back on.
    var isBackToVideoShown = false
    /// A phone's capsules, the download and the transcript as symbols; a wide window has room for their words.
    var isCompact = true

    @State private var isConfirmingRemoval = false
    @Environment(\.isEpisodeRowDialogShown) private var isRowDialogShown

    var body: some View {
        let episodesText = EpisodesText(localization: strings.localization)
        HStack(alignment: .top, spacing: 8) {
            capsules(episodesText)
            EpisodeWatchVoteCapsule(vote: state.vote, strings: strings, onEvent: onEvent)
        }
        .removalConfirmation(
            title: episodesText.text("download_remove_title"),
            message: episodesText.format("download_remove_message", Int(state.episodeNumber)),
            isPresented: $isConfirmingRemoval,
            strings: episodesText,
            onRemove: { onEvent(EpisodePlayerUiEventOnDeleteDownloadClick(episodeNumber: state.episodeNumber)) }
        )
        // The question was about the episode the capsule showed, so it goes when another one comes on.
        .onChange(of: state.episodeNumber) { _, _ in
            isConfirmingRemoval = false
        }
        // The player's celebration waits while it is up: no alert shows over it.
        .onChange(of: isConfirmingRemoval) { _, isShown in
            isRowDialogShown.wrappedValue = isShown
        }
        .onDisappear {
            if isConfirmingRemoval { isRowDialogShown.wrappedValue = false }
        }
    }

    private func capsules(_ episodesText: EpisodesText) -> some View {
        FlowCapsules {
            if isBackToVideoShown, state.isAudioOnly {
                WatchCapsule(title: strings.text("back_to_video"), systemImage: "play.rectangle", isSelected: false) {
                    onEvent(EpisodePlayerUiEventOnAudioOnlyToggle(isEnabled: false))
                }
            }
            downloadCapsule(episodesText)
            if !isTranscriptBeside {
                WatchCapsule(
                    title: strings.text("transcript"),
                    systemImage: "text.quote",
                    isSelected: state.isTranscriptOpen,
                    isIconOnly: isCompact
                ) {
                    onEvent(
                        state.isTranscriptOpen
                            ? EpisodePlayerUiEventOnTranscriptClose.shared
                            : EpisodePlayerUiEventOnTranscriptOpen.shared
                    )
                }
            }
            shareCapsule
            WatchCapsule(
                title: episodesText.text(state.isFinished ? "state_listened" : "mark_listened"),
                systemImage: state.isFinished ? "checkmark.circle.fill" : "checkmark.circle",
                isSelected: state.isFinished
            ) {
                onEvent(
                    EpisodePlayerUiEventOnFinishedToggle(episodeNumber: state.episodeNumber, isFinished: !state.isFinished)
                )
            }
            .accessibilityHint(episodesText.listenedToggleLabel(isFinished: state.isFinished))
        }
    }

    @ViewBuilder
    private var shareCapsule: some View {
        if let link = URL(string: state.shareLink) {
            ShareLink(
                item: link,
                subject: Text(state.title),
                preview: SharePreview(state.title)
            ) {
                WatchCapsuleLabel(
                    title: strings.text("share"),
                    systemImage: "square.and.arrow.up",
                    isSelected: false,
                    isIconOnly: isCompact
                )
            }
            // ShareLink has no action of its own; the style reports a tap, a click, VoiceOver and the keyboard alike.
            .buttonStyle(ReportingButtonStyle {
                onEvent(
                    EpisodePlayerUiEventOnLinkShare(
                        bookId: state.bookId,
                        episodeNumber: state.episodeNumber,
                        method: .shareSheet,
                        source: .shareButton,
                        hasStartTime: false
                    )
                )
            })
            .accessibilityLabel(strings.text("share"))
            .help(strings.text("share"))
        }
    }

    @ViewBuilder
    private func downloadCapsule(_ episodesText: EpisodesText) -> some View {
        let number = state.episodeNumber
        switch EpisodeRowDownloadKind(state.download) {
        case .hidden:
            EmptyView()
        case .notDownloaded:
            WatchCapsule(
                title: episodesText.text("download"),
                systemImage: "arrow.down.circle",
                isSelected: false,
                isIconOnly: isCompact
            ) {
                onEvent(EpisodePlayerUiEventOnDownloadClick(episodeNumber: number))
            }
        case let .downloading(percent):
            // How far it got, as the row's ring says it.
            WatchCapsule(
                title: "\(percent)%",
                systemImage: "stop.circle",
                isSelected: true,
                spokenTitle: episodesText.format("download_cancel", percent)
            ) {
                onEvent(EpisodePlayerUiEventOnCancelDownloadClick(episodeNumber: number))
            }
        case .downloaded:
            WatchCapsule(
                title: episodesText.text("download_downloaded"),
                systemImage: "arrow.down.circle.fill",
                isSelected: true,
                isIconOnly: isCompact
            ) {
                isConfirmingRemoval = true
            }
            .accessibilityHint(episodesText.text("download_remove_hint"))
        }
    }
}

/// A capsule of the watch page, filled while its setting is on. One drawn as its symbol alone still says its title to
/// VoiceOver and in its tooltip.
struct WatchCapsule: View {
    let title: String
    let systemImage: String
    let isSelected: Bool
    var isIconOnly = false
    /// What VoiceOver and the tooltip say, where the capsule's words alone don't tell what a tap does.
    var spokenTitle: String? = nil
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            WatchCapsuleLabel(title: title, systemImage: systemImage, isSelected: isSelected, isIconOnly: isIconOnly)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(spokenTitle ?? title)
        .help(spokenTitle ?? title)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

/// A plain button that reports its activation before doing it, however it was activated.
private struct ReportingButtonStyle: PrimitiveButtonStyle {
    let onTrigger: () -> Void

    func makeBody(configuration: Configuration) -> some View {
        Button {
            onTrigger()
            configuration.trigger()
        } label: {
            configuration.label
        }
        .buttonStyle(.plain)
    }
}

/// What a capsule draws: its symbol alone, or with its title, filled while its setting is on.
struct WatchCapsuleLabel: View {
    let title: String
    let systemImage: String
    let isSelected: Bool
    let isIconOnly: Bool

    var body: some View {
        Group {
            if isIconOnly {
                Image(systemName: systemImage)
                    .frame(width: 44)
            } else {
                Label(title, systemImage: systemImage)
                    .padding(.horizontal, 14)
            }
        }
        .font(.subheadline.weight(.semibold))
        .lineLimit(1)
        .frame(minHeight: 36)
        .foregroundStyle(isSelected ? Color.accentColor : Color.primary)
        .background(
            isSelected ? Color.accentColor.opacity(0.16) : Color(uiColor: .tertiarySystemFill),
            in: Capsule()
        )
        .contentShape(Capsule())
    }
}

/// Lays its capsules out in rows, wrapping to the next one when a row is full.
private struct FlowCapsules: Layout {
    private static let spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let rows = rows(width: proposal.width ?? .infinity, subviews: subviews)
        let height = rows.map(\.height).reduce(0, +) + Self.spacing * CGFloat(max(rows.count - 1, 0))
        let width = rows.map(\.width).max() ?? 0
        return CGSize(width: proposal.width ?? width, height: height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var y = bounds.minY
        for row in rows(width: bounds.width, subviews: subviews) {
            var x = bounds.minX
            for index in row.indices {
                let size = fittedSize(subviews[index], width: bounds.width)
                subviews[index].place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(size))
                x += size.width + Self.spacing
            }
            y += row.height + Self.spacing
        }
    }

    private struct Row {
        var indices: [Int] = []
        var width: CGFloat = 0
        var height: CGFloat = 0
    }

    /// A capsule's own size, no wider than the row, so text too large for it truncates rather than spills out.
    private func fittedSize(_ subview: LayoutSubview, width: CGFloat) -> CGSize {
        let ideal = subview.sizeThatFits(.unspecified)
        guard ideal.width > width, width.isFinite else { return ideal }
        return subview.sizeThatFits(ProposedViewSize(width: width, height: nil))
    }

    private func rows(width: CGFloat, subviews: Subviews) -> [Row] {
        var rows: [Row] = []
        var row = Row()
        for index in subviews.indices {
            let size = fittedSize(subviews[index], width: width)
            let added = row.indices.isEmpty ? size.width : row.width + Self.spacing + size.width
            if added > width, !row.indices.isEmpty {
                rows.append(row)
                row = Row(indices: [index], width: size.width, height: size.height)
            } else {
                row.indices.append(index)
                row.width = added
                row.height = max(row.height, size.height)
            }
        }
        if !row.indices.isEmpty { rows.append(row) }
        return rows
    }
}

/// The series in a card: its name, how many episodes are completed, and every episode, the one playing marked.
struct EpisodeWatchSeriesCard: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(alignment: .firstTextBaseline) {
                Text(state.bookName)
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                Spacer(minLength: 8)
                if let finished = state.finishedCount, let count = state.episodeCount {
                    Text(strings.format("series_finished", Int(finished.int32Value), Int(count.int32Value)))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }
            .padding(.horizontal, 6)
            .padding(.bottom, 6)
            EpisodeWatchEpisodeList(state: state, strings: strings, thumbnailWidth: 112, onEvent: onEvent)
        }
        .padding(EdgeInsets(top: 14, leading: 8, bottom: 8, trailing: 8))
        .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
    }
}

/// The series' episodes, as rows of the card or of the landscape panel.
struct EpisodeWatchEpisodeList: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let thumbnailWidth: CGFloat
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        let episodesText = EpisodesText(localization: strings.localization)
        LazyVStack(spacing: 2) {
            ForEach(state.episodes, id: \.number) { row in
                EpisodeWatchRow(
                    row: row,
                    bookName: state.bookName,
                    strings: strings,
                    episodesText: episodesText,
                    thumbnailWidth: thumbnailWidth,
                    onEvent: onEvent
                )
            }
        }
    }
}

/// An episode of the series: its thumbnail with its length, title, passage and download. A tap plays it here (or opens
/// the paywall for a Pro episode); the one on the player is marked.
private struct EpisodeWatchRow: View {
    let row: EpisodeRowUiModel
    let bookName: String
    let strings: EpisodePlayerText
    let episodesText: EpisodesText
    let thumbnailWidth: CGFloat
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    private var isCurrent: Bool {
        EpisodeRowPlaybackKind(row.playback) != .idle
    }

    var body: some View {
        HStack(spacing: 4) {
            Button(action: play) {
                HStack(spacing: 12) {
                    EpisodeTile(
                        episodeNumber: row.number,
                        progressPercent: row.progressPercent,
                        isFinished: row.isFinished,
                        isLocked: row.isLocked,
                        imageUrl: row.thumbnailUrl
                    )
                    .frame(width: thumbnailWidth)
                    .overlay(alignment: .bottomTrailing) {
                        Text(strings.format("duration_minutes", Int(row.durationMinutes)))
                            .font(.caption2.weight(.semibold).monospacedDigit())
                            .foregroundStyle(.white)
                            .padding(.horizontal, 5)
                            .padding(.vertical, 2)
                            .background(.black.opacity(0.7), in: RoundedRectangle(cornerRadius: 4))
                            .padding(4)
                    }
                    VStack(alignment: .leading, spacing: 2) {
                        Text(strings.format("row_title", Int(row.number), row.title))
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(isCurrent ? Color.accentColor : Color.primary)
                            .lineLimit(2)
                        Text(strings.rowPassage(row, bookName: bookName))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("\(episodesText.episodeNumber(row.number)), \(row.title)")
            .accessibilityValue(episodesText.rowState(row))
            .accessibilityHint(episodesText.rowDetails(row))
            .accessibilityAddTraits(isCurrent ? [.isButton, .isSelected] : .isButton)
            .accessibilityAction { play() }
            .accessibilityAction(named: episodesText.listenedToggleLabel(isFinished: row.isFinished)) { toggleFinished() }
            .contextMenu {
                Button(action: toggleFinished) {
                    Label(
                        episodesText.listenedToggleLabel(isFinished: row.isFinished),
                        systemImage: row.isFinished ? "circle.dashed" : "checkmark.circle"
                    )
                }
            }
            EpisodeRowDownloadControl(
                episodeNumber: row.number,
                download: row.download,
                strings: episodesText,
                onDownload: { onEvent(EpisodePlayerUiEventOnDownloadClick(episodeNumber: row.number)) },
                onCancel: { onEvent(EpisodePlayerUiEventOnCancelDownloadClick(episodeNumber: row.number)) },
                onRemove: { onEvent(EpisodePlayerUiEventOnDeleteDownloadClick(episodeNumber: row.number)) }
            )
        }
        .padding(6)
        .frame(minHeight: 79)
        .background(
            isCurrent ? Color.accentColor.opacity(0.12) : Color.clear,
            in: RoundedRectangle(cornerRadius: 18, style: .continuous)
        )
    }

    private func play() {
        onEvent(EpisodePlayerUiEventOnEpisodeRowClick(episodeNumber: row.number))
    }

    private func toggleFinished() {
        onEvent(EpisodePlayerUiEventOnFinishedToggle(episodeNumber: row.number, isFinished: !row.isFinished))
    }
}

/// The transcript under the stage, in place of the details and the series, with its own way back to them.
struct EpisodeWatchTranscriptPanel: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Text(strings.text("transcript"))
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                Spacer()
                Button {
                    onEvent(EpisodePlayerUiEventOnTranscriptClose.shared)
                } label: {
                    Image(systemName: "xmark")
                        .font(.body.weight(.semibold))
                        .frame(width: 44, height: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("close_transcript"))
            }
            .padding(.leading, 16)
            .padding(.trailing, 6)
            Divider()
            EpisodeTranscriptList(
                lines: state.transcript,
                currentLineNumber: state.currentLineNumber?.int32Value,
                strings: strings,
                onEvent: onEvent
            )
            .padding(.horizontal, 8)
        }
    }
}
