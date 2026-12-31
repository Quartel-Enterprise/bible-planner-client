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

/// The book's series of episodes, between its synopsis and its chapters: nothing while it is hidden, a skeleton of the
/// card from the first frame while it loads, a note while it isn't published, and once loaded its progress and the
/// button that continues it.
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
        case is BookEpisodesSectionUiStateComingSoon:
            Section {
                BookEpisodesComingSoonCard(strings: strings)
            }
        case is BookEpisodesSectionUiStateHidden:
            EmptyView()
        default:
            // The shared state too, before its first value: the chapters below never move once the card comes.
            Section {
                BookEpisodesCardSkeleton(strings: strings)
            }
        }
    }
}

private struct BookEpisodesComingSoonCard: View {
    let strings: EpisodesText

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 96

    var body: some View {
        EpisodeSeriesComingSoonRow(
            title: strings.text("coming_soon"),
            note: strings.text("coming_soon_body"),
            tileWidth: tileWidth
        )
        .padding(.vertical, 4)
    }
}

/// The card itself with nothing to read yet, so it takes the very height the loaded one will at any text size.
private struct BookEpisodesCardSkeleton: View {
    let strings: EpisodesText

    private static let placeholder = BookEpisodesSectionUiStateLoaded(
        bookId: .gen,
        coverUrl: nil,
        areCoverAnimationsEnabled: false,
        episodeCount: 10,
        listenedCount: 0,
        percent: 0,
        isCompleted: false,
        continueAction: SeriesContinueUiModel(episodeNumber: 1, kind: .start),
        isContinueLoading: false
    )

    var body: some View {
        BookEpisodesCard(state: Self.placeholder, strings: strings, onEvent: { _ in })
            .redacted(reason: .placeholder)
            .skeletonPulse()
            .disabled(true)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(strings.text("loading"))
    }
}

private struct BookEpisodesCard: View {
    let state: BookEpisodesSectionUiStateLoaded
    let strings: EpisodesText
    let onEvent: (any BookEpisodesSectionUiEvent) -> Void

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 96

    var body: some View {
        let progress = strings.progress(listened: state.listenedCount, total: state.episodeCount, percent: state.percent)
        let completed = state.isCompleted ? strings.text("series_completed") : nil
        VStack(alignment: .leading, spacing: 12) {
            EpisodeSeriesLinkRow(
                title: strings.seriesEpisodes(state.episodeCount),
                progress: progress,
                tileWidth: tileWidth,
                imageUrl: state.coverUrl,
                movingCover: state.areCoverAnimationsEnabled ? state.bookId : nil,
                accessibilityStatus: completed,
                action: { onEvent(BookEpisodesSectionUiEventOnCardClick.shared) },
                footer: {
                    if let completed {
                        EpisodeSeriesCompletedBadge(title: completed)
                    }
                }
            )
            ProgressView(value: Double(state.percent), total: 100)
                .tint(.accentColor)
                .accessibilityHidden(true)
            if let continueAction = state.continueAction {
                // Bordered, as Android's tonal button: listening sits beside the book's reading, not over it.
                Button {
                    onEvent(BookEpisodesSectionUiEventOnContinueClick.shared)
                } label: {
                    Label {
                        Text(strings.continueLabel(
                            kind: continueAction.kind,
                            episodeNumber: continueAction.episodeNumber
                        ))
                    } icon: {
                        // The spinner takes the icon's place, so the label doesn't move while the tap waits.
                        Image(systemName: "play.fill")
                            .opacity(state.isContinueLoading ? 0 : 1)
                            .overlay {
                                if state.isContinueLoading {
                                    ProgressView().controlSize(.small)
                                }
                            }
                    }
                    .labelStyle(.rowButton)
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(.accentColor)
                .accessibilityValue(state.isContinueLoading ? strings.text("loading") : "")
            }
        }
        .padding(.vertical, 4)
    }
}
