import Shared
import SwiftUI

/// The Episodes tab: what to keep listening to, and each book's series by group, with search.
struct EpisodesView: View {
    let model: EpisodesScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var groupTitles: [String: String] = [:]
    @State private var searchText = ""
    /// The ViewModel never changes the query on its own, so its query only fills the field once (a restored search):
    /// writing back every state would let a late one overwrite what was typed since.
    @State private var hasRestoredQuery = false

    /// Nil until the catalog loads, so a query typed or cleared meanwhile is still sent, and a retry doesn't blank it.
    private var searchQuery: String? {
        (model.state as? EpisodesUiStateLoaded)?.searchQuery
    }

    var body: some View {
        let strings = EpisodesText(localization: localization, groupTitles: groupTitles)
        EpisodesContent(state: model.state, strings: strings, onEvent: model.send, onBookClick: openSeries)
            .pageBar { bar in
                bar
                    .navigationTitle(strings.text("title"))
                    #if os(iOS)
                    // The tab bar names the tab, and the search field is the first thing under the bar.
                    .toolbar(removing: .title)
                    #endif
                    .searchable(
                        text: $searchText,
                        placement: .alwaysShown,
                        prompt: Text(strings.text("search_prompt"))
                    )
            }
            .onChange(of: searchText) { previous, query in
                guard query != searchQuery else { return }
                // The field's own clear and Cancel buttons empty it, which is a clear like Android's.
                if query.isEmpty && !previous.isEmpty {
                    model.send(EpisodesUiEventOnSearchClear.shared)
                } else {
                    model.send(EpisodesUiEventOnSearchQueryChange(query: query))
                }
            }
            .onChange(of: searchQuery, initial: true) { _, query in
                guard !hasRestoredQuery, let query else { return }
                hasRestoredQuery = true
                if query != searchText { searchText = query }
            }
            .environment(\.locale, localization.locale)
            .task(id: localization.languageTag) {
                // Runs on the main actor, which Kotlin suspend functions called from Swift require.
                // On a failure the headers stay empty instead of the screen failing.
                do {
                    groupTitles = try await NativeBookNames.shared.loadGroupTitles()
                } catch {
                    dlog("Failed to load the book group titles: \(error)", tag: "EPISODES")
                }
            }
            .followingAppLanguage($localization)
    }

    /// One series beside the list on a wide window: the ViewModel pops the open one before it opens another, and a tap
    /// on the open one's row leaves it.
    private func openSeries(_ bookId: BookId) {
        let pane = ListSidePane.shared
        guard pane.openItemId != bookId.name else { return }
        let openItemId = pane.openItemId.flatMap { name in BookId.entries.first { $0.name == name } }
        // The ViewModel pops the open series itself, and a second tap before the root draws it finds this one open.
        pane.closeOpenItem = nil
        pane.openItemId = bookId.name
        model.send(EpisodesUiEventOnBookClick(bookId: bookId, openBookId: openItemId))
    }
}

/// Keeps the list from stretching across a wide screen.
private let episodesMaxWidth: CGFloat = 760

private struct EpisodesContent: View {
    let state: (any EpisodesUiState)?
    let strings: EpisodesText
    let onEvent: (any EpisodesUiEvent) -> Void
    let onBookClick: (BookId) -> Void

    var body: some View {
        switch state {
        case let loaded as EpisodesUiStateLoaded:
            list(loaded)
        case let failed as EpisodesUiStateFailed:
            EpisodesFailureView(strings: strings, isAppCheckRejected: failed.isAppCheckRejected) {
                onEvent(EpisodesUiEventOnRetryClick.shared)
            }
        default:
            SkeletonPage(label: strings.text("loading"), maxWidth: episodesMaxWidth, spacing: 20) {
                SkeletonBlock(height: 110, cornerRadius: GroupedCard.cornerRadius)
                SkeletonBlock(height: 240, cornerRadius: GroupedCard.cornerRadius)
                SkeletonBlock(height: 240, cornerRadius: GroupedCard.cornerRadius)
            }
        }
    }

    private func list(_ state: EpisodesUiStateLoaded) -> some View {
        List {
            if let continueListening = state.continueListening {
                Section(strings.text("continue_listening")) {
                    EpisodesContinueCard(continueListening: continueListening, strings: strings) {
                        onEvent(EpisodesUiEventOnContinueClick.shared)
                    }
                }
            }
            if state.hasFailedSeries {
                Section {
                    EpisodesPartialFailureRow(strings: strings) {
                        onEvent(EpisodesUiEventOnRetryClick.shared)
                    }
                }
            }
            ForEach(state.groups, id: \.groupKey) { group in
                Section(strings.groupTitle(group.group)) {
                    ForEach(group.books, id: \.bookId) { book in
                        EpisodesBookRow(book: book, strings: strings) {
                            onBookClick(book.bookId)
                        }
                    }
                }
            }
            // Below the retry row, so neither covers the other on a short screen.
            if state.isSearchEmpty && state.hasFailedSeries {
                Section {
                    ContentUnavailableView(strings.text("empty_search"), systemImage: "magnifyingglass")
                }
            }
        }
        .groupedList()
        .readableColumn(maxWidth: episodesMaxWidth)
        .overlay {
            if state.isSearchEmpty && !state.hasFailedSeries {
                ContentUnavailableView(strings.text("empty_search"), systemImage: "magnifyingglass")
            }
        }
    }
}

/// What to keep listening to: the episode, its book and the continue label, played with a tap.
private struct EpisodesContinueCard: View {
    let continueListening: EpisodesContinueUiModel
    let strings: EpisodesText
    let action: () -> Void

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 120

    var body: some View {
        let label = strings.continueLabel(kind: continueListening.kind, episodeNumber: continueListening.episodeNumber)
        Button(action: action) {
            HStack(spacing: 14) {
                EpisodeTile(
                    episodeNumber: continueListening.episodeNumber,
                    progressPercent: continueListening.progressPercent,
                    isFinished: continueListening.isFinished,
                    isLocked: continueListening.isLocked,
                    imageUrl: continueListening.thumbnailUrl
                )
                .frame(width: tileWidth)
                VStack(alignment: .leading, spacing: 2) {
                    Text(continueListening.bookName)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                    Text(continueListening.title)
                        .font(.headline)
                        .lineLimit(2)
                    Text(label)
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(Color.accentColor)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: continueListening.isLocked ? "lock.circle.fill" : "play.circle.fill")
                    .font(.title)
                    .foregroundStyle(Color.accentColor)
                    .accessibilityHidden(true)
            }
            .padding(.vertical, 4)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(continueListening.bookName), \(continueListening.title)")
        .accessibilityValue(continueListening.isLocked ? strings.text("state_pro") : "")
        .accessibilityHint(label)
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
    }
}

/// A book's series: its name, how much of it was heard, whether it was all heard, and a chevron to open it; or, while
/// it isn't published, a note that it is coming.
private struct EpisodesBookRow: View {
    let book: EpisodeBookUiModel
    let strings: EpisodesText
    let action: () -> Void

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 88

    var body: some View {
        if book.isComingSoon {
            EpisodeSeriesComingSoonRow(title: book.name, note: strings.text("coming_soon"), tileWidth: tileWidth)
                .padding(.vertical, 2)
        } else {
            linkRow
        }
    }

    private var linkRow: some View {
        let completed = book.isCompleted ? strings.text("series_completed") : nil
        return EpisodeSeriesLinkRow(
            title: book.name,
            progress: strings.progress(listened: book.listenedCount, total: book.episodeCount, percent: book.percent),
            tileWidth: tileWidth,
            imageUrl: book.coverUrl,
            accessibilityStatus: completed,
            action: action
        ) {
            if let completed {
                EpisodeSeriesCompletedBadge(title: completed)
            }
            ProgressView(value: Double(book.percent), total: 100)
                .tint(.accentColor)
        }
        .padding(.vertical, 2)
    }
}

/// The catalog couldn't load, so only the downloaded series are listed; without this row there'd be no way to try again.
private struct EpisodesPartialFailureRow: View {
    let strings: EpisodesText
    let onRetry: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: "icloud.slash")
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
            Text(strings.text("partial_failed"))
                .frame(maxWidth: .infinity, alignment: .leading)
            Button(strings.text("retry"), action: onRetry)
                .buttonStyle(.borderless)
        }
    }
}

/// The whole list or the whole series couldn't load: what happened and a way to try again. App Check refusing the app
/// gets its own message, since checking the connection won't help.
struct EpisodesFailureView: View {
    let strings: EpisodesText
    let isAppCheckRejected: Bool
    let onRetry: () -> Void

    var body: some View {
        ContentUnavailableView {
            Label(
                strings.text(isAppCheckRejected ? "app_check_failed" : "failed"),
                systemImage: isAppCheckRejected ? "exclamationmark.shield" : "icloud.slash"
            )
        } actions: {
            Button(strings.text("retry"), action: onRetry)
                .buttonStyle(.borderedProminent)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }
}

extension EpisodeBookGroupUiModel {
    /// A stable identity for the group's section, which a book's progress or a search changing inside it keeps.
    var groupKey: String {
        BookGroupTitles.key(group)
    }
}
