import Observation
import Shared
import SwiftUI

/// Keeps the ViewModel of the book's series card beside the book's own, and follows its state and actions.
@Observable
final class BookEpisodesSectionModel {
    private(set) var state: (any BookEpisodesSectionUiState)? = nil

    @ObservationIgnored private let connection: ViewModelConnection<BookEpisodesSectionViewModel>

    init(route: BookDetailsNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createBookEpisodesSection(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in
                    if action is BookEpisodesSectionUiActionShowPlaybackFailure {
                        EpisodesNotice.showPlaybackFailure()
                    }
                },
            ]
        }
    }

    func send(_ event: any BookEpisodesSectionUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }
}

/// The book's series of episodes, between its synopsis and its chapters: nothing while it is hidden, a placeholder
/// while it loads, and once loaded its progress and the button that continues it.
struct BookEpisodesSection: View {
    let model: BookEpisodesSectionModel
    let localization: NativeLocalization

    var body: some View {
        let strings = EpisodesText(localization: localization)
        switch model.state {
        case let loaded as BookEpisodesSectionUiStateLoaded:
            Section {
                BookEpisodesCard(state: loaded, strings: strings, onEvent: model.send)
            }
        case is BookEpisodesSectionUiStateLoading:
            Section {
                SkeletonBlock(height: 72)
                    .accessibilityLabel(strings.text("loading"))
            }
        default:
            EmptyView()
        }
    }
}

private struct BookEpisodesCard: View {
    let state: BookEpisodesSectionUiStateLoaded
    let strings: EpisodesText
    let onEvent: (any BookEpisodesSectionUiEvent) -> Void

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 96

    var body: some View {
        let progress = strings.progress(listened: state.listenedCount, total: state.episodeCount, percent: state.percent)
        VStack(alignment: .leading, spacing: 12) {
            Button {
                onEvent(BookEpisodesSectionUiEventOnCardClick.shared)
            } label: {
                HStack(spacing: 14) {
                    EpisodeSeriesTile()
                        .frame(width: tileWidth)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(strings.seriesEpisodes(state.episodeCount))
                            .font(.headline)
                        Text(progress)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                            .monospacedDigit()
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    Image(systemName: "chevron.forward")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(strings.seriesEpisodes(state.episodeCount))
            .accessibilityValue(progress)
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { onEvent(BookEpisodesSectionUiEventOnCardClick.shared) }
            ProgressView(value: Double(state.percent), total: 100)
                .tint(.accentColor)
                .accessibilityHidden(true)
            if let continueAction = state.continueAction {
                // Bordered, as Android's tonal button: listening sits beside the book's reading, not over it.
                Button {
                    onEvent(BookEpisodesSectionUiEventOnContinueClick.shared)
                } label: {
                    Label(
                        strings.continueLabel(kind: continueAction.kind, episodeNumber: continueAction.episodeNumber),
                        systemImage: "play.fill"
                    )
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(.accentColor)
            }
        }
        .padding(.vertical, 4)
    }
}
