import SwiftUI
import WatchShared

/// Every episode, by book, with what was already heard.
struct WatchEpisodeListScreen: View {
    let onOpenPlayer: (WatchEpisodeRoute) -> Void

    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createEpisodeList() },
            onAction: handle
        ) { uiState, presenter in
            content(uiState, onEvent: presenter.onEvent)
        }
        .navigationTitle {
            Text(WatchText.text("all_episodes"))
                .foregroundStyle(.tint)
        }
    }

    @ViewBuilder private func content(
        _ uiState: any WatchEpisodeListUiState,
        onEvent: @escaping (any WatchEpisodeListUiEvent) -> Void
    ) -> some View {
        switch uiState {
        case let state as WatchEpisodeListUiStateLoaded:
            List {
                ForEach(state.series, id: \.bookId) { series in
                    WatchEpisodeSeriesSection(series: series, onEvent: onEvent)
                }
            }
        case let state as WatchEpisodeListUiStateUnavailable:
            WatchEpisodesUnavailablePage(reason: state.reason) { onEvent(WatchEpisodeListUiEventOnRetryClick.shared) }
        default: ProgressView()
        }
    }

    private func handle(_ action: any WatchEpisodeListUiAction) {
        guard let action = action as? WatchEpisodeListUiActionOpenPlayer else { return }
        onOpenPlayer(
            WatchEpisodeRoute(
                bookId: action.bookId,
                episodeNumber: Int(action.episodeNumber),
                shouldResume: true
            )
        )
    }
}

private struct WatchEpisodeSeriesSection: View {
    let series: WatchEpisodeSeriesModel
    let onEvent: (any WatchEpisodeListUiEvent) -> Void

    var body: some View {
        Section {
            ForEach(series.rows, id: \.number) { row in
                Button {
                    onEvent(WatchEpisodeListUiEventOnEpisodeClick(bookId: series.bookId, row: row))
                } label: {
                    WatchEpisodeRow(row: row)
                }
            }
        } header: {
            VStack(alignment: .leading) {
                Text(WatchScreens.shared.getBookName(bookId: series.bookId))
                    .font(.headline)
                    .foregroundStyle(.primary)
                Text(WatchText.text("episodes_completed", Int(series.completedCount), Int(series.episodeCount)))
                    .font(.footnote)
            }
            .textCase(nil)
        }
    }
}

private struct WatchEpisodeRow: View {
    let row: WatchEpisodeRowModel

    var body: some View {
        HStack(spacing: 6) {
            VStack(alignment: .leading) {
                Text(WatchText.text("episode_row_details", Int(row.number), Int(row.minutes)))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                Text(row.title)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            switch row.status {
            case .playing: icon("waveform", label: "episode_playing").foregroundStyle(.tint)
            case .locked: icon("lock.fill", label: "episode_locked").foregroundStyle(.secondary)
            case .completed: icon("checkmark.circle.fill", label: "episode_completed").foregroundStyle(.tint)
            default: EmptyView()
            }
        }
    }

    private func icon(_ symbol: String, label: String) -> some View {
        Image(systemName: symbol)
            .imageScale(.small)
            .accessibilityLabel(WatchText.text(label))
    }
}
