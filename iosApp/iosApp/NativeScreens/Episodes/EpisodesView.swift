import Shared
import SwiftUI

/// The Episodes tab: what to keep listening to, and each book's series by group, with search.
struct EpisodesView: View {
    let model: EpisodesScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var groupTitles: [String: String] = [:]
    @State private var searchText = ""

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
            .onChange(of: searchText) { _, query in
                guard query != searchQuery else { return }
                // The field's own clear and Cancel buttons empty it too, so an empty query stands for both.
                model.send(EpisodesUiEventOnSearchQueryChange(query: query))
            }
            .onChange(of: searchQuery, initial: true) { _, query in
                if let query, query != searchText { searchText = query }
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
        #if os(iOS)
        // The Compose root never lays a series beside the list, nor resets the pane, so it opens over the list there.
        guard AppRootKind.current == .swiftUI else {
            model.send(EpisodesUiEventOnBookClick(bookId: bookId, openBookId: nil))
            return
        }
        #endif
        let pane = BooksSidePane.shared
        guard pane.openBookId != bookId.name else { return }
        let openBookId = pane.openBookId.flatMap { name in BookId.entries.first { $0.name == name } }
        // The ViewModel pops the open series itself, and a second tap before the root draws it finds this one open.
        pane.closeOpenBook = nil
        pane.openBookId = bookId.name
        model.send(EpisodesUiEventOnBookClick(bookId: bookId, openBookId: openBookId))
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
        case is EpisodesUiStateFailed:
            EpisodesFailureView(strings: strings) {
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
                    isLocked: continueListening.isLocked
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

/// A book's series: its name, how much of it was heard, and a chevron to open it.
private struct EpisodesBookRow: View {
    let book: EpisodeBookUiModel
    let strings: EpisodesText
    let action: () -> Void

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 88

    var body: some View {
        let progress = strings.progress(listened: book.listenedCount, total: book.episodeCount, percent: book.percent)
        Button(action: action) {
            HStack(spacing: 14) {
                EpisodeSeriesTile()
                    .frame(width: tileWidth)
                VStack(alignment: .leading, spacing: 4) {
                    Text(book.name)
                        .font(.headline)
                    Text(progress)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                    ProgressView(value: Double(book.percent), total: 100)
                        .tint(.accentColor)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.forward")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.tertiary)
                    .accessibilityHidden(true)
            }
            .padding(.vertical, 2)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(book.name)
        .accessibilityValue(progress)
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
    }
}

/// A series that failed beside others that loaded would otherwise just be missing, with no way to try it again.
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

/// The whole list or the whole series couldn't load: what happened and a way to try again.
struct EpisodesFailureView: View {
    let strings: EpisodesText
    let onRetry: () -> Void

    var body: some View {
        ContentUnavailableView {
            Label(strings.text("failed"), systemImage: "icloud.slash")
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
        NativeBookNames.shared.getGroupKey(group: group)
    }
}
