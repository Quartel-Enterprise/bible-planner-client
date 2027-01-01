import Shared
import SwiftUI

/// The Books tab: the books by group and testament, with search, filters, sorting and a list or grid layout.
struct BooksView: View {
    let model: BooksScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var groupTitles: [String: String] = [:]
    @State private var testamentTitles: [String: String] = [:]
    @State private var searchText = ""

    private var searchQuery: String {
        success?.searchQuery ?? ""
    }

    private var success: BooksUiStateSuccess? {
        model.state as? BooksUiStateSuccess
    }

    var body: some View {
        let strings = BooksText(localization: localization, groupTitles: groupTitles, testamentTitles: testamentTitles)
        let searchStrings = SearchText(localization: localization)
        BooksContent(
            state: model.state,
            latestState: { model.state },
            scrollToTopRequest: model.scrollToTopRequest,
            strings: strings,
            onEvent: { event in
                // One book beside the list: the open one leaves before another opens, and stays on a tap on its row.
                if let click = event as? BooksUiEventOnBookClick,
                   !ListSidePane.shared.willOpen(bookId: click.book.id.name) {
                    return
                }
                model.send(event)
            }
        )
        .pageBar { bar in
            bar
                .navigationTitle(strings.text("title"))
                #if os(iOS)
                // The tab bar names the tab, and the search field is the first thing under the bar's buttons.
                .toolbar(removing: .title)
                #endif
                .searchable(
                    text: $searchText,
                    placement: .alwaysShown,
                    prompt: Text(strings.text("search_prompt"))
                )
                #if os(iOS)
                .searchFieldMicrophone(
                    isShown: success != nil && searchText.isEmpty,
                    strings: searchStrings
                ) {
                    model.send(BooksUiEventOnVoiceSearchClick.shared)
                }
                #endif
        }
        // Return in the search field opens the first passage when the text is a reference.
        .onSubmit(of: .search) {
            model.send(BooksUiEventOnSearchSubmit.shared)
        }
        .onChange(of: searchText) { _, query in
            // A query the ViewModel already holds came from it (a tapped suggestion), not from typing.
            guard query != searchQuery else { return }
            model.send(BooksUiEventOnSearchQueryChange(query: query))
        }
        .onChange(of: searchQuery, initial: true) { _, query in
            if query != searchText { searchText = query }
        }
        .voiceSearchSheet(
            voiceSearch: success?.voiceSearch,
            microphonePicker: success?.microphonePicker,
            strings: searchStrings,
            hint: strings.text("voice_hint")
        ) { action in
            model.send(action.booksEvent)
        }
        .environment(\.locale, localization.locale)
        .task(id: localization.languageTag) {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            // On a failure the headers stay empty instead of the screen failing.
            do {
                groupTitles = try await NativeBookNames.shared.loadGroupTitles()
            } catch {
                dlog("Failed to load the book group titles: \(error)", tag: "BOOKS")
            }
            do {
                testamentTitles = try await NativeBookNames.shared.loadTestamentTitles()
            } catch {
                dlog("Failed to load the testament titles: \(error)", tag: "BOOKS")
            }
        }
        .followingAppLanguage($localization)
    }
}

private enum RowID {
    static let top = "books_top"
    static let resultsHeader = "books_results_header"
    static let referenceNotice = "books_reference_notice"
    static let reference = "books_reference"
}

private struct BooksContent: View {
    /// Keeps the grid's cards and the list's rows from stretching across a wide iPad screen.
    private let regularContentMaxWidth: CGFloat = 900

    let state: (any BooksUiState)?
    /// The screen's state at the moment of the call, newer than `state` inside a deferred block.
    let latestState: () -> (any BooksUiState)?
    let scrollToTopRequest: Int
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    private var searchStrings: SearchText {
        SearchText(localization: strings.localization)
    }

    /// Whether the books have a wide screen's room: two columns in the list, and a grid that fits what it can.
    @State private var isWide = false
    private let sidePane = ListSidePane.shared
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    #if os(iOS)
    /// The magnification at the pinch's last step, so each further spread or close steps once more.
    @State private var pinchStepMagnification: CGFloat = 1
    @GestureState private var isPinching = false
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #else
    @Environment(\.isPageCovered) private var isPageCovered
    @State private var isOnScreen = false
    #endif

    var body: some View {
        // Success with no books at all means the books aren't loaded yet (the database is still being seeded).
        if let success = state as? BooksUiStateSuccess, !success.books.isEmpty {
            ScrollViewReader { proxy in
                layout(state: success)
                    .overlay {
                        if isEmpty(success) {
                            ContentUnavailableView(
                                strings.text("empty_title"),
                                systemImage: "book.closed",
                                description: Text(strings.text("empty_message"))
                            )
                        }
                    }
                    .onChange(of: scrollToTopRequest) {
                        // Next turn of the main queue, so the list already has the rows the same state swapped in.
                        DispatchQueue.main.async {
                            // Read again here: the request can reach the view before the state it goes with.
                            guard let current = latestState() as? BooksUiStateSuccess else { return }
                            withAnimation {
                                scrollToTop(proxy, state: current)
                            }
                        }
                    }
            }
            .pageBar { bar in
                bar.toolbar { toolbarContent(state: success) }
            }
        } else {
            BooksSkeleton(label: strings.text("loading"), maxWidth: regularContentMaxWidth)
        }
    }

    /// A phone has the bar's leading side free and no height to spare, so the testament menu goes there.
    private var isTestamentInBar: Bool {
        #if os(iOS)
        horizontalSizeClass == .compact || verticalSizeClass == .compact
        #else
        false
        #endif
    }

    private func scrollToTop(_ proxy: ScrollViewProxy, state: BooksUiStateSuccess) {
        // With the picker in the bar a list has no row for the top, so its first book stands for it. The grid and the
        // two-column list have the top marker, which a tall first card centered would scroll past.
        if isTestamentInBar, state.shouldShowTestamentToggle, BookLayoutKind(state.layoutFormat) == .list,
           !usesTwoColumnList, let first = state.visibleGroups.first?.books.first {
            proxy.scrollTo(first.id, anchor: .center)
            return
        }
        // Nothing is above the top, so centering it stops at the start, while `.top` lands a header under the search
        // field. A search's card can be taller than half the screen: its start is what has to show.
        let isTopCard = !state.shouldShowTestamentToggle &&
            (state.searchCorrection != nil || state.referenceNotice != nil)
        proxy.scrollTo(RowID.top, anchor: isTopCard ? .top : .center)
    }

    /// The top of a stack whose picker is in the bar. It stays outside the groups: an id that moved between their
    /// headers left a lazy stack showing the previous filter's title.
    @ViewBuilder
    private func topMarker(state: BooksUiStateSuccess) -> some View {
        if isTestamentInBar, state.shouldShowTestamentToggle {
            Color.clear
                .frame(height: 1)
                .id(RowID.top)
        }
    }

    private func isEmpty(_ state: BooksUiStateSuccess) -> Bool {
        state.shouldShowTestamentToggle
            ? state.visibleGroups.isEmpty
            : state.filteredBooks.isEmpty && state.referencePassages.isEmpty && state.referenceNotice == nil
    }

    /// From this width a list row would stretch, so the list lays its books out in two columns.
    private let wideMinWidth: CGFloat = 600
    private let accessibilityCardMinWidth: CGFloat = 220

    /// An accessibility text size needs the whole width for a row.
    private var usesTwoColumnList: Bool {
        isWide && !dynamicTypeSize.isAccessibilitySize
    }

    private func layout(state: BooksUiStateSuccess) -> some View {
        Group {
            let kind = BookLayoutKind(state.layoutFormat)
            switch kind {
            case .list:
                if usesTwoColumnList {
                    twoColumnList(state: state)
                } else {
                    list(state: state)
                }
            case .grid, .gridMedium, .gridDense:
                zoomableGrid(state: state, density: kind)
            }
        }
        .readsWidth(atLeast: wideMinWidth, $isWide)
        .scrollsCovers()
        .environment(\.areCoverAnimationsEnabled, state.areCoverAnimationsEnabled)
        #if os(macOS)
        // The View menu's ⌘+ and ⌘− (MacApp), which only the books on screen answer.
        .onAppear { isOnScreen = true }
        .onDisappear { isOnScreen = false }
        .onReceive(NotificationCenter.default.publisher(for: .booksGridLargerCards)) { _ in
            zoomFromKeyboard(.largercards)
        }
        .onReceive(NotificationCenter.default.publisher(for: .booksGridSmallerCards)) { _ in
            zoomFromKeyboard(.smallercards)
        }
        #endif
    }

    // MARK: Grid size

    /// The grid, whose cards a pinch grows or shrinks one density at a time. The Mac uses the View menu instead.
    private func zoomableGrid(state: BooksUiStateSuccess, density: BookLayoutKind) -> some View {
        #if os(iOS)
        grid(state: state, density: density)
            .simultaneousGesture(
                MagnifyGesture()
                    .updating($isPinching) { _, isPinching, _ in isPinching = true }
                    .onChanged { value in
                        let ratio = value.magnification / pinchStepMagnification
                        guard ratio >= 1.25 || ratio <= 0.8 else { return }
                        pinchStepMagnification = value.magnification
                        onEvent(BooksUiEventOnGridZoom(zoom: ratio > 1 ? .largercards : .smallercards, source: .pinch))
                    }
            )
            // Also after a cancelled pinch, which never ends.
            .onChange(of: isPinching) {
                if !isPinching { pinchStepMagnification = 1 }
            }
        #else
        grid(state: state, density: density)
        #endif
    }

    #if os(macOS)
    private func zoomFromKeyboard(_ zoom: BookGridZoom) {
        guard isOnScreen, !isPageCovered else { return }
        onEvent(BooksUiEventOnGridZoom(zoom: zoom, source: .keyboard))
    }
    #endif

    private func gridColumns(density: BookLayoutKind) -> [GridItem] {
        let spacing: CGFloat = density == .grid ? 12 : 8
        if isWide {
            // An accessibility text size needs a wider card than any density's.
            let minimum = dynamicTypeSize.isAccessibilitySize ? accessibilityCardMinWidth : density.wideCardMinWidth
            return [GridItem(.adaptive(minimum: minimum), spacing: spacing)]
        }
        // An accessibility text size keeps the two columns, the fewest the grid has.
        let count = dynamicTypeSize.isAccessibilitySize ? 2 : density.narrowGridColumns
        return Array(repeating: GridItem(.flexible(), spacing: spacing, alignment: .top), count: count)
    }

    // MARK: Two-column list

    /// The list on a wide screen: each group's books in two cards side by side, read down the first and then the
    /// second, so a row stays short enough to read its name and its progress together.
    private func twoColumnList(state: BooksUiStateSuccess) -> some View {
        ScrollView {
            FoldColumnsReader { foldColumns in
                LazyVStack(alignment: .leading, spacing: 12) {
                    if state.shouldShowTestamentToggle {
                        if !isTestamentInBar {
                            testamentPicker(state: state)
                                .frame(maxWidth: foldColumns?.leadingWidth ?? 420)
                                .id(RowID.top)
                        }
                        ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                            gridHeader(strings.groupTitle(presentationGroup.group))
                            bookColumns(presentationGroup.books, state: state, foldColumns: foldColumns)
                        }
                    } else {
                        Group {
                            searchCorrection(state: state)
                            reference(state: state)
                        }
                        .leadingColumn(foldColumns)
                        if !state.filteredBooks.isEmpty {
                            gridHeader(strings.booksCount(state.filteredBooks.count))
                                .id(resultsHeaderID(state))
                        }
                        bookColumns(state.filteredBooks, state: state, foldColumns: foldColumns)
                    }
                }
                .id(contentID(state))
            }
            .background(alignment: .top) { topMarker(state: state) }
            .padding()
            .frame(maxWidth: regularContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }

    private func bookColumns(
        _ books: [BookPresentationModel],
        state: BooksUiStateSuccess,
        foldColumns: FoldColumns?
    ) -> some View {
        BookColumns(
            books: books,
            searchQuery: state.highlightQuery,
            strings: strings,
            foldColumns: foldColumns,
            onEvent: onEvent
        )
    }

    // MARK: List

    private func list(state: BooksUiStateSuccess) -> some View {
        List {
            if state.shouldShowTestamentToggle {
                if !isTestamentInBar {
                    Section {
                        testamentPicker(state: state)
                            .id(RowID.top)
                    }
                }
                ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                    Section(strings.groupTitle(presentationGroup.group)) {
                        bookRows(presentationGroup.books, state: state)
                    }
                }
            } else {
                if let correction = state.searchCorrection {
                    Section {
                        correctionView(correction)
                            .id(RowID.top)
                    }
                }
                if let notice = state.referenceNotice {
                    Section {
                        SearchReferenceNoticeView(notice: notice, strings: searchStrings)
                            .id(noticeID(state))
                    }
                }
                if !state.referencePassages.isEmpty {
                    Section {
                        ForEach(Array(state.referencePassages.enumerated()), id: \.offset) { _, passage in
                            BooksPassageRow(passage: passage, strings: strings, onEvent: onEvent)
                        }
                    } header: {
                        Text(strings.text("search_go_to"))
                            .id(passagesID(state))
                    }
                }
                if !state.filteredBooks.isEmpty {
                    Section {
                        bookRows(state.filteredBooks, state: state)
                    } header: {
                        Text(strings.booksCount(state.filteredBooks.count))
                            .id(resultsHeaderID(state))
                    }
                }
            }
        }
        .groupedList()
        #if os(macOS)
        .id(contentID(state))
        #endif
    }

    private func bookRows(_ books: [BookPresentationModel], state: BooksUiStateSuccess) -> some View {
        ForEach(books, id: \.id) { book in
            let isOpen = sidePane.shownBookId == book.id.name
            BookRow(
                book: book,
                searchQuery: state.highlightQuery,
                strings: strings,
                isOpen: isOpen,
                onEvent: onEvent
            )
            .listRowBackground(isOpen ? GroupedCard.selectedRowBackground : nil)
        }
    }

    // MARK: Grid

    private func grid(state: BooksUiStateSuccess, density: BookLayoutKind) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if state.shouldShowTestamentToggle {
                    if !isTestamentInBar {
                        testamentPicker(state: state)
                            .id(RowID.top)
                    }
                } else {
                    searchCorrection(state: state)
                    reference(state: state)
                    if !state.filteredBooks.isEmpty {
                        gridHeader(strings.booksCount(state.filteredBooks.count))
                            .id(resultsHeaderID(state))
                    }
                }
                LazyVGrid(
                    columns: gridColumns(density: density),
                    alignment: .leading,
                    spacing: density == .grid ? 12 : 8
                ) {
                    if state.shouldShowTestamentToggle {
                        ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                            Section {
                                bookCards(presentationGroup.books, state: state, density: density)
                            } header: {
                                gridHeader(strings.groupTitle(presentationGroup.group))
                            }
                        }
                    } else {
                        bookCards(state.filteredBooks, state: state, density: density)
                    }
                }
                .id(contentID(state))
            }
            .background(alignment: .top) { topMarker(state: state) }
            .padding()
            .frame(maxWidth: regularContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }

    private func bookCards(_ books: [BookPresentationModel], state: BooksUiStateSuccess, density: BookLayoutKind) -> some View {
        ForEach(books, id: \.id) { book in
            BookCard(
                book: book,
                density: density,
                searchQuery: state.highlightQuery,
                strings: strings,
                isOpen: sidePane.shownBookId == book.id.name,
                onEvent: onEvent
            )
        }
    }

    /// Which sections there are: every book by group, or what a search found. Why: `RowID.top` and a book's id move from
    /// one section to another as these change. A lazy container then keeps what it already drew, a name with no match
    /// marked or the testaments over the results, and the Mac's list, a table, throws, which closes the app.
    private func contentID(_ state: BooksUiStateSuccess) -> [Bool] {
        [
            state.shouldShowTestamentToggle,
            // Why: the top moves between the picker inside the stack and the marker outside it.
            isTestamentInBar,
            state.searchCorrection != nil,
            state.referenceNotice != nil,
            !state.referencePassages.isEmpty,
            !state.filteredBooks.isEmpty,
        ]
    }

    /// The results header is the top of the list unless a reference or a corrected search comes above it.
    private func resultsHeaderID(_ state: BooksUiStateSuccess) -> String {
        let hasAbove = state.searchCorrection != nil || state.referenceNotice != nil || !state.referencePassages.isEmpty
        return hasAbove ? RowID.resultsHeader : RowID.top
    }

    /// A reference to a misspelled book comes below its correction, which is the top of the list then.
    private func noticeID(_ state: BooksUiStateSuccess) -> String {
        state.searchCorrection == nil ? RowID.top : RowID.referenceNotice
    }

    private func passagesID(_ state: BooksUiStateSuccess) -> String {
        state.searchCorrection == nil && state.referenceNotice == nil ? RowID.top : RowID.reference
    }

    /// A reference's notice and passages in the grid and the two-column list, which have no list sections to hold them.
    @ViewBuilder
    private func reference(state: BooksUiStateSuccess) -> some View {
        if let notice = state.referenceNotice {
            SearchReferenceNoticeView(notice: notice, strings: searchStrings)
                .padding()
                .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
                .id(noticeID(state))
        }
        if !state.referencePassages.isEmpty {
            gridHeader(strings.text("search_go_to"))
                .id(passagesID(state))
            VStack(spacing: 12) {
                ForEach(Array(state.referencePassages.enumerated()), id: \.offset) { _, passage in
                    BooksPassageRow(passage: passage, strings: strings, onEvent: onEvent)
                }
            }
            .padding()
            .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
        }
    }

    /// The corrected search's card in the grid and the two-column list, which have no list sections to hold it.
    @ViewBuilder
    private func searchCorrection(state: BooksUiStateSuccess) -> some View {
        if let correction = state.searchCorrection {
            correctionView(correction)
                .padding()
                .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
                .id(RowID.top)
        }
    }

    private func correctionView(_ correction: SearchCorrectionModel<BookId>) -> some View {
        SearchCorrectionView(correction: correction, strings: searchStrings) { suggestion in
            onEvent(BooksUiEventOnSearchSuggestionClick(suggestion: suggestion))
        }
    }

    private func gridHeader(_ title: String) -> some View {
        Text(title)
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 12)
            .accessibilityAddTraits(.isHeader)
    }

    // MARK: Testament

    private func testamentPicker(state: BooksUiStateSuccess) -> some View {
        let selection = testamentSelection(state: state)
        return AdaptiveSegmentedPicker { isMenu in
            testamentOptions(selection: selection, isMenu: isMenu)
        }
    }

    /// The picker as the bar's menu, named by the selected testament's short title.
    private func testamentMenu(state: BooksUiStateSuccess) -> some View {
        let selectedFilter = state.selectedTestamentFilter
        return Menu {
            testamentOptions(selection: testamentSelection(state: state), isMenu: true)
                .pickerStyle(.inline)
        } label: {
            HStack(spacing: 4) {
                Image(systemName: strings.testamentSymbol(selectedFilter))
                Text(strings.testamentShortTitle(selectedFilter))
                Image(systemName: "chevron.up.chevron.down")
                    .imageScale(.small)
            }
        }
        .accessibilityLabel(strings.text("testament"))
        .accessibilityValue(strings.testamentTitle(selectedFilter))
    }

    private func testamentOptions(selection: Binding<BookTestamentFilter>, isMenu: Bool) -> some View {
        Picker(strings.text("testament"), selection: selection) {
            ForEach(BookTestamentFilter.entries, id: \.self) { filter in
                PickerOptionLabel(
                    title: strings.testamentTitle(filter),
                    systemImage: strings.testamentSymbol(filter),
                    isMenu: isMenu
                )
                .tag(filter)
            }
        }
    }

    private func testamentSelection(state: BooksUiStateSuccess) -> Binding<BookTestamentFilter> {
        let selectedFilter = state.selectedTestamentFilter
        return Binding<BookTestamentFilter>(
            get: { selectedFilter },
            set: { filter in
                if filter != selectedFilter {
                    onEvent(BooksUiEventOnTestamentSelect(testamentFilter: filter))
                }
            }
        )
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private func toolbarContent(state: BooksUiStateSuccess) -> some ToolbarContent {
        if isTestamentInBar, state.shouldShowTestamentToggle {
            ToolbarItem(placement: .leadingBar) {
                testamentMenu(state: state)
            }
        }
        ToolbarItemGroup(placement: .trailingBar) {
            // On iOS the microphone sits inside the search field (`searchFieldMicrophone`). The Mac's field takes
            // no button, so there it sits beside the menus while the search is empty.
            #if os(macOS)
            if state.searchQuery.isEmpty {
                VoiceSearchButton(strings: searchStrings) {
                    onEvent(BooksUiEventOnVoiceSearchClick.shared)
                }
            }
            #endif
            filterMenu(state: state)
            viewOptionsMenu(state: state)
        }
    }

    private func filterMenu(state: BooksUiStateSuccess) -> some View {
        let isFiltering = state.filterOptions.contains { $0.isSelected }
        let options = Dictionary(
            state.filterOptions.compactMap { option in
                BookFilterKind(option.type).map { kind in (kind, option) }
            },
            uniquingKeysWith: { first, _ in first }
        )
        let kinds = state.filterOptions.compactMap { BookFilterKind($0.type) }
        return Menu {
            ListFilterSection(
                title: nil,
                options: kinds,
                isSelected: { options[$0]?.isSelected == true },
                label: { Label(strings.filterTitle($0), systemImage: strings.filterSymbol($0)) },
                onToggle: { kind in
                    if let type = options[kind]?.type {
                        onEvent(BooksUiEventOnToggleFilter(filterType: type))
                    }
                }
            )
        } label: {
            Label(strings.text("filter"), systemImage: BarSymbol.filter(isActive: isFiltering))
        }
    }

    private func viewOptionsMenu(state: BooksUiStateSuccess) -> some View {
        let selectedLayout = state.layoutFormat
        let layoutSelection = Binding<BookLayoutFormat>(
            get: { selectedLayout },
            set: { format in
                if format != selectedLayout {
                    onEvent(BooksUiEventOnLayoutFormatSelect(layoutFormat: format))
                }
            }
        )
        return Menu {
            Picker(strings.text("layout"), selection: layoutSelection) {
                ForEach(BookLayoutFormat.entries, id: \.self) { format in
                    let kind = BookLayoutKind(format)
                    // An accessibility size keeps two columns whatever the density, so the options don't count them.
                    Label(
                        strings.layoutTitle(kind, namesColumns: !isWide && !dynamicTypeSize.isAccessibilitySize),
                        systemImage: strings.layoutSymbol(kind)
                    )
                        .tag(format)
                }
            }
            .pickerStyle(.inline)
            NameSortSection(strings: searchStrings, selectedOrder: state.sortOrder) { order in
                onEvent(BooksUiEventOnSortOrderSelect(sortOrder: order))
            }
        } label: {
            Label(strings.text("view_options"), systemImage: BarSymbol.more)
        }
    }
}

#if os(macOS)
extension Notification.Name {
    static let booksGridLargerCards = Notification.Name("BooksGridLargerCards")
    static let booksGridSmallerCards = Notification.Name("BooksGridSmallerCards")
}
#endif

extension VoiceSearchSheetAction {
    /// The books' event for what the person did in the voice search sheet.
    var booksEvent: BooksUiEvent {
        switch self {
        case .cancel: BooksUiEventOnVoiceSearchCancel.shared
        case .retry: BooksUiEventOnVoiceSearchRetry.shared
        case .openSettings: BooksUiEventOnMicrophoneSettingsClick.shared
        case .dismissDenied: BooksUiEventOnMicrophoneDeniedDismiss.shared
        case let .selectMicrophone(id): BooksUiEventOnMicrophoneSelect(microphoneId: id)
        }
    }
}

extension VoiceSearchReport {
    /// The books' event for what a voice search heard.
    var booksEvent: BooksUiEvent {
        switch self {
        case let .transcript(transcript): BooksUiEventOnVoiceSearchTranscript(transcript: transcript)
        case let .result(transcript): BooksUiEventOnVoiceSearchResult(transcript: transcript)
        case let .failure(failure): BooksUiEventOnVoiceSearchFailure(failure: failure)
        case let .microphonesAvailable(microphones, defaultMicrophoneId):
            BooksUiEventOnMicrophonesAvailable(microphones: microphones, defaultMicrophoneId: defaultMicrophoneId)
        case .pickedMicrophoneUnavailable: BooksUiEventOnPickedMicrophoneUnavailable.shared
        }
    }
}
