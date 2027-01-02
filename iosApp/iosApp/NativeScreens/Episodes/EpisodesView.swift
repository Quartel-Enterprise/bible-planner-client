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

    private var loaded: EpisodesUiStateLoaded? {
        model.state as? EpisodesUiStateLoaded
    }

    /// Nil until the catalog loads, so a query typed or cleared meanwhile is still sent, and a retry doesn't blank it.
    private var searchQuery: String? {
        loaded?.searchQuery
    }

    var body: some View {
        let strings = EpisodesText(localization: localization, groupTitles: groupTitles)
        let searchStrings = SearchText(localization: localization)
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
                    #if os(iOS)
                    .searchFieldMicrophone(
                        isShown: loaded != nil && searchText.isEmpty,
                        strings: searchStrings
                    ) {
                        model.send(EpisodesUiEventOnVoiceSearchClick.shared)
                    }
                    #endif
            }
            // Return in the search field plays the first episode a reference points at.
            .onSubmit(of: .search) {
                model.send(EpisodesUiEventOnSearchSubmit.shared)
            }
            .onChange(of: searchText) { previous, query in
                guard query != searchQuery else { return }
                model.takesNextQuery = false
                // The field's own clear and Cancel buttons empty it, which is a clear like Android's.
                if query.isEmpty && !previous.isEmpty {
                    model.send(EpisodesUiEventOnSearchClear.shared)
                } else {
                    model.send(EpisodesUiEventOnSearchQueryChange(query: query))
                }
            }
            .onChange(of: searchQuery, initial: true) { _, query in
                guard let query else { return }
                if hasRestoredQuery {
                    // A tapped suggestion or a spoken search, which the ViewModel writes into the search itself.
                    guard model.takesNextQuery else { return }
                    model.takesNextQuery = false
                } else {
                    hasRestoredQuery = true
                }
                if query != searchText { searchText = query }
            }
            .voiceSearchSheet(
                voiceSearch: loaded?.voiceSearch,
                microphonePicker: loaded?.microphonePicker,
                strings: searchStrings,
                hint: EpisodesText(localization: localization, groupTitles: groupTitles).text("voice_hint")
            ) { action in
                model.send(action.episodesEvent)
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
            EpisodesFailureView(strings: strings, isAppCheckRejected: failed.isAppCheckRejected, cause: failed.cause) {
                onEvent(EpisodesUiEventOnRetryClick.shared)
            }
        default:
            EpisodesSkeleton(label: strings.text("loading"))
        }
    }

    private var searchStrings: SearchText {
        SearchText(localization: strings.localization)
    }

    private func list(_ state: EpisodesUiStateLoaded) -> some View {
        List {
            if let continueListening = state.continueListening {
                Section {
                    if !continueListening.isTabIntroduced {
                        Text(strings.aboutEpisodes(isIntroductionFree: continueListening.isFree))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                    EpisodesContinueCard(continueListening: continueListening, strings: strings) {
                        onEvent(EpisodesUiEventOnContinueClick.shared)
                    }
                    if let proContinuation = continueListening.proContinuation {
                        EpisodesProContinuationRow(proContinuation: proContinuation, strings: strings) {
                            onEvent(EpisodesUiEventOnProContinuationClick.shared)
                        }
                    }
                } header: {
                    Text(strings.suggestionTitle(continueListening))
                }
            }
            searchSections(state)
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
                        bookRow(book, areCoversMoving: state.areCoverAnimationsEnabled)
                    }
                }
            }
            // Sorted by name, the series leave the Bible's groups for one list.
            if !state.sortedBooks.isEmpty {
                Section {
                    ForEach(state.sortedBooks, id: \.bookId) { book in
                        bookRow(book, areCoversMoving: state.areCoverAnimationsEnabled)
                    }
                }
            }
            // Below the retry row, so neither covers the other on a short screen.
            if (state.isSearchEmpty || state.isFilterEmpty) && state.hasFailedSeries {
                Section {
                    ContentUnavailableView(
                        strings.text("empty_search"),
                        systemImage: state.isFilterEmpty ? "line.3.horizontal.decrease.circle" : "magnifyingglass"
                    )
                }
            }
        }
        .scrollsCovers()
        .groupedList()
        .readableColumn(maxWidth: episodesMaxWidth)
        .overlay {
            if state.isSearchEmpty && !state.hasFailedSeries {
                ContentUnavailableView(strings.text("empty_search"), systemImage: "magnifyingglass")
            } else if state.isFilterEmpty && !state.hasFailedSeries {
                ContentUnavailableView(
                    strings.text("empty_search"),
                    systemImage: "line.3.horizontal.decrease.circle"
                )
            }
        }
        .pageBar { bar in
            bar.toolbar {
                ToolbarItemGroup(placement: .trailingBar) {
                    // On the Mac alone and while the search is empty, as on the Books tab.
                    #if os(macOS)
                    if state.searchQuery.isEmpty {
                        VoiceSearchButton(strings: searchStrings) {
                            onEvent(EpisodesUiEventOnVoiceSearchClick.shared)
                        }
                    }
                    #endif
                    ListSortMenu(strings: searchStrings, selectedOrder: state.sortOrder) { order in
                        onEvent(EpisodesUiEventOnSortOrderSelect(sortOrder: order))
                    }
                    filterMenu(state)
                }
            }
        }
    }

    private func bookRow(_ book: EpisodeBookUiModel, areCoversMoving: Bool) -> some View {
        let isOpen = ListSidePane.shared.shownSeriesId == book.bookId.name
        return EpisodesBookRow(book: book, areCoversMoving: areCoversMoving, strings: strings) {
            onBookClick(book.bookId)
        }
        .listRowBackground(isOpen ? GroupedCard.selectedRowBackground : nil)
        .accessibilityAddTraits(isOpen ? .isSelected : [])
    }

    /// A testament, how far the person got and the downloads; the ViewModel keeps one testament and one progress on.
    private func filterMenu(_ state: EpisodesUiStateLoaded) -> some View {
        let options = Dictionary(
            state.filterOptions.compactMap { option in
                EpisodeFilterKind(option.type).map { kind in (kind, option) }
            },
            uniquingKeysWith: { first, _ in first }
        )
        let isFiltering = state.filterOptions.contains { $0.isSelected }
        // The shared state says which group each option shows in, in the menu's order.
        var groups: [(title: String, kinds: [EpisodeFilterKind])] = []
        for option in state.filterOptions {
            guard let kind = EpisodeFilterKind(option.type) else { continue }
            let title = strings.filterGroupTitle(option.type.group)
            if let last = groups.indices.last, groups[last].title == title {
                groups[last].kinds.append(kind)
            } else {
                groups.append((title: title, kinds: [kind]))
            }
        }
        return Menu {
            ForEach(groups, id: \.title) { group in
                ListFilterSection(
                    title: group.title,
                    options: group.kinds,
                    isSelected: { options[$0]?.isSelected == true },
                    label: { Label(strings.filterTitle($0), systemImage: strings.filterSymbol($0)) },
                    onToggle: { kind in
                        if let type = options[kind]?.type {
                            onEvent(EpisodesUiEventOnToggleFilter(filterType: type))
                        }
                    }
                )
            }
        } label: {
            Label(searchStrings.text("filter"), systemImage: BarSymbol.filter(isActive: isFiltering))
        }
    }

    /// What a search adds above the series: the corrected search's card with the other close names, then a reference's
    /// notice and the episodes it points at.
    @ViewBuilder
    private func searchSections(_ state: EpisodesUiStateLoaded) -> some View {
        if let correction = state.searchCorrection {
            Section {
                SearchCorrectionView(correction: correction, strings: searchStrings) { suggestion in
                    onEvent(EpisodesUiEventOnSearchSuggestionClick(suggestion: suggestion))
                }
            }
        }
        if let notice = state.searchNotice {
            Section {
                SearchReferenceNoticeView(notice: notice, strings: searchStrings)
            }
        }
        if !state.searchEpisodes.isEmpty {
            Section(strings.text("search_episodes")) {
                ForEach(state.searchEpisodes, id: \.searchId) { episode in
                    EpisodesSearchEpisodeRow(episode: episode, strings: strings) {
                        onEvent(EpisodesUiEventOnSearchEpisodeClick(bookId: episode.bookId, episodeNumber: episode.row.number))
                    }
                }
            }
        }
    }
}

/// An episode a reference in the search points at ("genesis 3"): its book and number, title, chapters and length,
/// played with a tap.
private struct EpisodesSearchEpisodeRow: View {
    let episode: EpisodeSearchEpisodeUiModel
    let strings: EpisodesText
    let action: () -> Void

    var body: some View {
        let row = episode.row
        let caption = strings.searchEpisodeCaption(episode)
        Button(action: action) {
            EpisodeRowLabel(row: row, caption: caption, strings: strings)
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(caption), \(row.title)")
        .accessibilityValue(strings.rowState(row))
        .accessibilityHint(strings.rowDetails(row))
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
    }
}

extension EpisodeSearchEpisodeUiModel {
    /// A reference can point at episodes of more than one book, so the book is part of the identity.
    var searchId: String {
        "\(bookId.name)-\(row.number)"
    }
}

/// What to keep listening to: the episode, its book and the continue label, played with a tap.
private struct EpisodesContinueCard: View {
    let continueListening: EpisodesContinueUiModel
    let strings: EpisodesText
    let action: () -> Void

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 120

    var body: some View {
        let label = strings.suggestionAction(continueListening)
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
                    Text(strings.suggestionBook(continueListening))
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
        .accessibilityLabel("\(strings.suggestionBook(continueListening)), \(continueListening.title)")
        .accessibilityValue(continueListening.isLocked ? strings.text("state_pro") : "")
        .accessibilityHint(label)
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
    }
}

/// Where the series heard last goes on for someone without Pro, under the episode they can play.
private struct EpisodesProContinuationRow: View {
    let proContinuation: EpisodesProContinuationUiModel
    let strings: EpisodesText
    let action: () -> Void

    var body: some View {
        let title = strings.format("continue_book", proContinuation.bookName)
        let episode = strings.format(
            "continue_book_episode",
            Int(proContinuation.episodeNumber),
            proContinuation.title
        )
        Button(action: action) {
            HStack(spacing: 14) {
                Image(systemName: "lock.fill")
                    .foregroundStyle(.secondary)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.subheadline.weight(.medium))
                    Text(episode)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Text(strings.text("pro"))
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(Color.accentColor)
            }
            .padding(.vertical, 4)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(title)
        .accessibilityValue("\(episode), \(strings.text("state_pro"))")
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
    }
}

/// A book's series: its name, how much of it was heard, whether it was all heard, and a chevron to open it; or, while
/// it isn't published, a note that it is coming.
private struct EpisodesBookRow: View {
    let book: EpisodeBookUiModel
    let areCoversMoving: Bool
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
            progress: strings.bookDetails(book),
            tileWidth: tileWidth,
            imageUrl: book.coverUrl,
            movingCover: areCoversMoving ? book.bookId : nil,
            accessibilityStatus: completed,
            action: action
        ) {
            if let completed {
                EpisodeSeriesCompletedBadge(title: completed)
            }
            if book.unstartedAccess == nil {
                ProgressView(value: Double(book.percent), total: 100)
                    .tint(.accentColor)
            }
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
    let cause: ConnectionFailureCause?
    let onRetry: () -> Void

    var body: some View {
        if let cause {
            ConnectionFailureView(cause: cause, subject: \.episodes, onRetry: onRetry)
                .background(Color(uiColor: .systemGroupedBackground))
        } else {
            unavailable
        }
    }

    private var unavailable: some View {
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
