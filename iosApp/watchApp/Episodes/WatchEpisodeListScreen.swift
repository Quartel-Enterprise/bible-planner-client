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
                .navigationTitle { title(uiState) }
        }
    }

    /// The app's color is hard to read over the first series' cover.
    private func title(_ uiState: any WatchEpisodeListUiState) -> some View {
        let isOverCover = (uiState as? WatchEpisodeListUiStateLoaded)?.series.first?.coverUrl != nil
        return Text(WatchText.text("all_episodes"))
            .foregroundStyle(isOverCover ? AnyShapeStyle(.white) : AnyShapeStyle(.tint))
    }

    @ViewBuilder private func content(
        _ uiState: any WatchEpisodeListUiState,
        onEvent: @escaping (any WatchEpisodeListUiEvent) -> Void
    ) -> some View {
        switch uiState {
        case let state as WatchEpisodeListUiStateLoaded:
            GeometryReader { screen in
                List {
                    ForEach(state.series, id: \.bookId) { series in
                        WatchEpisodeSeriesSection(
                            series: series,
                            isFirst: series.bookId == state.series.first?.bookId,
                            screen: screen,
                            onEvent: onEvent
                        )
                    }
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
    let isFirst: Bool
    let screen: GeometryProxy
    let onEvent: (any WatchEpisodeListUiEvent) -> Void

    @State private var cover: WatchCover

    init(
        series: WatchEpisodeSeriesModel,
        isFirst: Bool,
        screen: GeometryProxy,
        onEvent: @escaping (any WatchEpisodeListUiEvent) -> Void
    ) {
        self.series = series
        self.isFirst = isFirst
        self.screen = screen
        self.onEvent = onEvent
        _cover = State(initialValue: .initial(url: series.coverUrl))
    }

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
            header
                .textCase(nil)
                .watchCover($cover, url: series.coverUrl)
        }
    }

    @ViewBuilder private var header: some View {
        if cover == .missing {
            VStack(alignment: .leading) { names }
        } else {
            VStack { names }
                .frame(maxWidth: .infinity, minHeight: coverHeight, alignment: .bottom)
                .background(alignment: .bottom) {
                    WatchCoverImage(cover: cover, width: coverWidth, topShade: isFirst ? WatchCoverImage.clockShade : 1)
                }
        }
    }

    @ViewBuilder private var names: some View {
        Text(WatchScreens.shared.getBookName(bookId: series.bookId))
            .font(.headline)
            .foregroundStyle(.primary)
        Text(WatchText.text("episodes_completed", Int(series.completedCount), Int(series.episodeCount)))
            .font(.footnote)
    }

    private var coverWidth: CGFloat {
        screen.size.width + screen.safeAreaInsets.leading + screen.safeAreaInsets.trailing
    }

    /// The first one goes up behind the clock, so the list only gives it the height below that.
    private var coverHeight: CGFloat {
        let height = coverWidth / WatchCoverImage.aspectRatio
        return isFirst ? max(height - screen.safeAreaInsets.top, 0) : height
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
