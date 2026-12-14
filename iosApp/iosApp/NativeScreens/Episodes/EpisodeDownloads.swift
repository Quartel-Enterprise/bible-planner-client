import Shared
import SwiftUI

/// A row's download control: download, the progress ring that cancels it, or the downloaded mark that removes it once
/// confirmed. Nothing where the platform keeps no downloads.
struct EpisodeRowDownloadControl: View {
    let episodeNumber: Int32
    let download: any EpisodeRowDownload
    let strings: EpisodesText
    let onEvent: (any EpisodeSeriesUiEvent) -> Void

    @State private var isConfirmingRemoval = false
    @Environment(\.isEpisodeRowDialogShown) private var isRowDialogShown
    @ScaledMetric(relativeTo: .body) private var ringSize: CGFloat = 24

    var body: some View {
        Group {
            switch EpisodeRowDownloadKind(download) {
            case .hidden:
                EmptyView()
            case .notDownloaded:
                symbolButton("arrow.down.circle", label: strings.text("download")) {
                    onEvent(EpisodeSeriesUiEventOnDownloadClick(episodeNumber: episodeNumber))
                }
            case let .downloading(percent):
                DownloadIconButton(
                    label: strings.format("download_cancel", percent),
                    action: { onEvent(EpisodeSeriesUiEventOnCancelDownloadClick(episodeNumber: episodeNumber)) }
                ) {
                    DownloadProgressRing(percent: percent)
                        .frame(width: ringSize, height: ringSize)
                }
            case .downloaded:
                symbolButton("arrow.down.circle.fill", label: strings.text("download_downloaded")) {
                    isConfirmingRemoval = true
                }
                .accessibilityHint(strings.text("download_remove_hint"))
            }
        }
        .removalConfirmation(
            title: strings.text("download_remove_title"),
            message: strings.format("download_remove_message", Int(episodeNumber)),
            isPresented: $isConfirmingRemoval,
            strings: strings
        ) {
            onEvent(EpisodeSeriesUiEventOnDeleteDownloadClick(episodeNumber: episodeNumber))
        }
        .onChange(of: isConfirmingRemoval) { _, isShown in
            isRowDialogShown.wrappedValue = isShown
        }
        // A row that leaves with its confirmation up would otherwise hold the series' celebration back for good.
        .onDisappear {
            if isConfirmingRemoval { isRowDialogShown.wrappedValue = false }
        }
    }

    private func symbolButton(_ systemImage: String, label: String, action: @escaping () -> Void) -> some View {
        DownloadIconButton(label: label, action: action) {
            Image(systemName: systemImage)
                .font(.title3)
                .foregroundStyle(Color.accentColor)
        }
    }
}

/// Borderless, so a list row's other button keeps its own tap area, and as big as a finger.
private struct DownloadIconButton<Content: View>: View {
    let label: String
    let action: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        Button(action: action) {
            content
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(label)
        .help(label)
    }
}

extension EnvironmentValues {
    /// Whether a row's removal confirmation is up, which the series' celebration waits for: no alert shows over it.
    @Entry var isEpisodeRowDialogShown: Binding<Bool> = .constant(false)
}

/// How much of the episode came down, around a stop mark that cancels it. A spinner until the audio's size is known,
/// whose spokes leave no room for the mark.
private struct DownloadProgressRing: View {
    let percent: Int

    var body: some View {
        if percent == 0 {
            ProgressView()
                .controlSize(.small)
        } else {
            ZStack {
                Circle()
                    .stroke(Color.secondary.opacity(0.3), lineWidth: 2.5)
                Circle()
                    .trim(from: 0, to: CGFloat(percent) / 100)
                    .stroke(Color.accentColor, style: StrokeStyle(lineWidth: 2.5, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .animation(.linear, value: percent)
                Image(systemName: "stop.fill")
                    .font(.system(size: 8, weight: .bold))
                    .foregroundStyle(Color.accentColor)
            }
        }
    }
}

/// Every episode downloaded on the device, of any series, with what each takes, so space can be freed from any series.
struct EpisodeDownloadsSheet: View {
    let downloads: EpisodeDownloadsUiModel
    let strings: EpisodesText
    let onEvent: (any EpisodeSeriesUiEvent) -> Void
    let onClose: () -> Void

    @State private var isConfirmingRemoveAll = false

    var body: some View {
        SheetNavigation(title: strings.text("downloads"), closeTitle: strings.text("close"), onClose: onClose) {
            if downloads.items.isEmpty {
                ContentUnavailableView {
                    Label(strings.text("downloads"), systemImage: "arrow.down.circle")
                } description: {
                    Text(strings.text("downloads_empty"))
                }
            } else {
                list
            }
        }
        .environment(\.locale, strings.locale)
        .presentationDetents([.medium, .large])
        #if os(macOS)
        .frame(minWidth: 360, idealWidth: 420, minHeight: 300, idealHeight: 420)
        #endif
    }

    private var list: some View {
        Form {
            Section {
                ForEach(downloads.items, id: \.listKey) { item in
                    EpisodeDownloadItemRow(item: item, strings: strings) {
                        onEvent(
                            EpisodeSeriesUiEventOnDeleteListedDownloadClick(
                                bookId: item.bookId,
                                episodeNumber: item.episodeNumber,
                                language: item.language
                            )
                        )
                    }
                }
            } footer: {
                Text(strings.format("downloads_total", strings.fileSize(downloads.totalBytes)))
            }
            Section {
                Button(strings.text("downloads_remove_all"), role: .destructive) {
                    isConfirmingRemoveAll = true
                }
                .choiceRowButtonStyle()
                // On the button, so an iPad points its popover at it.
                .removalConfirmation(
                    title: strings.text("downloads_remove_all_title"),
                    message: strings.text("downloads_remove_all_message"),
                    isPresented: $isConfirmingRemoveAll,
                    strings: strings
                ) {
                    onEvent(EpisodeSeriesUiEventOnDeleteAllDownloadsClick.shared)
                }
            }
        }
    }
}

private struct EpisodeDownloadItemRow: View {
    let item: EpisodeDownloadItemUiModel
    let strings: EpisodesText
    let onRemove: () -> Void

    var body: some View {
        let title = strings.downloadTitle(item)
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                Text(strings.downloadDetails(item))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityElement(children: .combine)
            DownloadIconButton(
                label: strings.format("downloads_remove_item", item.bookName, Int(item.episodeNumber)),
                action: onRemove
            ) {
                Image(systemName: "trash")
                    .foregroundStyle(.red)
            }
        }
    }
}

private extension EpisodeDownloadItemUiModel {
    /// A download is one episode of one book in one language.
    var listKey: String {
        "\(bookId.name)-\(episodeNumber)-\(language.name)"
    }
}

private extension View {
    /// Asks before a download goes, since the episode then needs a connection again: Remove, or Keep.
    func removalConfirmation(
        title: String,
        message: String,
        isPresented: Binding<Bool>,
        strings: EpisodesText,
        onRemove: @escaping () -> Void
    ) -> some View {
        confirmationDialog(title, isPresented: isPresented, titleVisibility: .visible) {
            Button(strings.text("download_remove"), role: .destructive, action: onRemove)
            Button(strings.text("download_keep"), role: .cancel) {}
        } message: {
            Text(message)
        }
    }
}
