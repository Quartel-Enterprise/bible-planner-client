import Shared
import SwiftUI

/// The Books tab: the books by group and testament, with search, filters, sorting and a list or grid layout.
struct BooksView: View {
    let model: BooksScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var groupTitles: [String: String] = [:]
    @State private var testamentTitles: [String: String] = [:]
    @State private var searchText = ""
    @State private var shownVoiceSearch: (any BookVoiceSearchState)?

    private var searchQuery: String {
        (model.state as? BooksUiStateSuccess)?.searchQuery ?? ""
    }

    private var voiceSearch: (any BookVoiceSearchState)? {
        (model.state as? BooksUiStateSuccess)?.voiceSearch
    }

    /// Changes whenever the sheet should show something else, including each new transcript.
    private var voiceSearchKind: String {
        guard let voiceSearch else { return "" }
        if let listening = voiceSearch as? BookVoiceSearchStateListening { return "listening:\(listening.transcript)" }
        return String(describing: type(of: voiceSearch))
    }

    /// A swipe down closes the sheet as its own dismiss button does; when the ViewModel hides it, SwiftUI sets nothing.
    private var isVoiceSheetShown: Binding<Bool> {
        Binding(
            get: { voiceSearch != nil && !(voiceSearch is BookVoiceSearchStateHidden) },
            set: { isShown in
                guard !isShown else { return }
                if voiceSearch is BookVoiceSearchStateMicrophoneDenied {
                    model.send(BooksUiEventOnMicrophoneDeniedDismiss.shared)
                } else {
                    model.send(BooksUiEventOnVoiceSearchCancel.shared)
                }
            }
        )
    }

    var body: some View {
        let strings = BooksText(localization: localization, groupTitles: groupTitles, testamentTitles: testamentTitles)
        BooksContent(
            state: model.state,
            scrollToTopRequest: model.scrollToTopRequest,
            strings: strings,
            onEvent: { event in
                // One book beside the list: the open one leaves before another opens, and stays on a tap on its row.
                if let click = event as? BooksUiEventOnBookClick,
                   !BooksSidePane.shared.willOpen(bookId: click.book.id.name) {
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
        // Why: a blocked microphone shows in the same sheet; an alert presented while the sheet leaves never appears.
        .sheet(isPresented: isVoiceSheetShown) {
            if let shownVoiceSearch {
                BooksVoiceSearchSheet(
                    voiceSearch: shownVoiceSearch,
                    microphonePicker: (model.state as? BooksUiStateSuccess)?.microphonePicker,
                    strings: strings,
                    onEvent: model.send
                )
            }
        }
        .onChange(of: voiceSearchKind, initial: true) {
            // Keeps what the sheet showed while it slides away, instead of redrawing it for the hidden state.
            if let voiceSearch, !(voiceSearch is BookVoiceSearchStateHidden) {
                shownVoiceSearch = voiceSearch
            }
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
    static let reference = "books_reference"
}

private struct BooksContent: View {
    /// Keeps the grid's cards and the list's rows from stretching across a wide iPad screen.
    private let regularContentMaxWidth: CGFloat = 900

    let state: (any BooksUiState)?
    let scrollToTopRequest: Int
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    /// Whether the books have a wide screen's room: two columns in the list, and a grid that fits what it can.
    @State private var isWide = false
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    #if os(iOS)
    /// The magnification at the pinch's last step, so each further spread or close steps once more.
    @State private var pinchStepMagnification: CGFloat = 1
    @GestureState private var isPinching = false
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
                            withAnimation {
                                proxy.scrollTo(RowID.top, anchor: .top)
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

    private func isEmpty(_ state: BooksUiStateSuccess) -> Bool {
        state.shouldShowTestamentToggle
            ? state.visibleGroups.isEmpty
            : state.filteredBooks.isEmpty && state.referencePassages.isEmpty && state.referenceNotice == nil
    }

    /// From this width a list row would stretch, so the list lays its books out in two columns.
    private let wideMinWidth: CGFloat = 600
    private let accessibilityCardMinWidth: CGFloat = 220

    private func layout(state: BooksUiStateSuccess) -> some View {
        Group {
            let kind = BookLayoutKind(state.layoutFormat)
            switch kind {
            case .list:
                // An accessibility text size needs the whole width for a row.
                if isWide, !dynamicTypeSize.isAccessibilitySize {
                    twoColumnList(state: state)
                } else {
                    list(state: state)
                }
            case .grid, .gridMedium, .gridDense:
                zoomableGrid(state: state, density: kind)
            }
        }
        .onGeometryChange(for: Bool.self) { geometry in
            geometry.size.width >= wideMinWidth
        } action: { isWide in
            self.isWide = isWide
        }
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
            LazyVStack(alignment: .leading, spacing: 12) {
                if state.shouldShowTestamentToggle {
                    testamentPicker(state: state)
                        .frame(maxWidth: 420)
                        .id(RowID.top)
                    ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                        gridHeader(strings.groupTitle(presentationGroup.group))
                        BookColumns(books: presentationGroup.books, searchQuery: state.highlightQuery, strings: strings, onEvent: onEvent)
                    }
                } else {
                    reference(state: state)
                    searchCorrection(state: state)
                    if !state.filteredBooks.isEmpty {
                        gridHeader(strings.booksCount(state.filteredBooks.count))
                            .id(resultsHeaderID(state))
                    }
                    BookColumns(books: state.filteredBooks, searchQuery: state.highlightQuery, strings: strings, onEvent: onEvent)
                }
            }
            .padding()
            .frame(maxWidth: regularContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }

    // MARK: List

    private func list(state: BooksUiStateSuccess) -> some View {
        List {
            if state.shouldShowTestamentToggle {
                Section {
                    testamentPicker(state: state)
                        .id(RowID.top)
                }
                ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                    Section(strings.groupTitle(presentationGroup.group)) {
                        bookRows(presentationGroup.books, state: state)
                    }
                }
            } else {
                if let notice = state.referenceNotice {
                    Section {
                        BooksReferenceNoticeView(notice: notice, strings: strings)
                            .id(RowID.top)
                    }
                }
                if !state.referencePassages.isEmpty {
                    Section {
                        ForEach(Array(state.referencePassages.enumerated()), id: \.offset) { _, passage in
                            BooksPassageRow(passage: passage, strings: strings, onEvent: onEvent)
                        }
                    } header: {
                        Text(strings.text("search_go_to"))
                            .id(state.referenceNotice == nil ? RowID.top : RowID.reference)
                    }
                }
                if let correction = state.searchCorrection {
                    Section {
                        BooksSearchCorrectionView(correction: correction, strings: strings, onEvent: onEvent)
                            .id(RowID.top)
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
    }

    private func bookRows(_ books: [BookPresentationModel], state: BooksUiStateSuccess) -> some View {
        ForEach(books, id: \.id) { book in
            BookRow(book: book, searchQuery: state.highlightQuery, strings: strings, onEvent: onEvent)
        }
    }

    // MARK: Grid

    private func grid(state: BooksUiStateSuccess, density: BookLayoutKind) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if state.shouldShowTestamentToggle {
                    testamentPicker(state: state)
                        .id(RowID.top)
                } else {
                    reference(state: state)
                    searchCorrection(state: state)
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
            }
            .padding()
            .frame(maxWidth: regularContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }

    private func bookCards(_ books: [BookPresentationModel], state: BooksUiStateSuccess, density: BookLayoutKind) -> some View {
        ForEach(books, id: \.id) { book in
            BookCard(book: book, density: density, searchQuery: state.highlightQuery, strings: strings, onEvent: onEvent)
        }
    }

    /// The results header is the top of the list unless a reference or a corrected search comes above it.
    private func resultsHeaderID(_ state: BooksUiStateSuccess) -> String {
        let hasAbove = state.searchCorrection != nil || state.referenceNotice != nil || !state.referencePassages.isEmpty
        return hasAbove ? RowID.resultsHeader : RowID.top
    }

    /// A reference's notice and passages in the grid and the two-column list, which have no list sections to hold them.
    @ViewBuilder
    private func reference(state: BooksUiStateSuccess) -> some View {
        if let notice = state.referenceNotice {
            BooksReferenceNoticeView(notice: notice, strings: strings)
                .padding()
                .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
                .id(RowID.top)
        }
        if !state.referencePassages.isEmpty {
            gridHeader(strings.text("search_go_to"))
                .id(state.referenceNotice == nil ? RowID.top : RowID.reference)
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
            BooksSearchCorrectionView(correction: correction, strings: strings, onEvent: onEvent)
                .padding()
                .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
                .id(RowID.top)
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
        let selectedFilter = state.selectedTestamentFilter
        let selection = Binding<BookTestamentFilter>(
            get: { selectedFilter },
            set: { filter in
                if filter != selectedFilter {
                    onEvent(BooksUiEventOnTestamentSelect(testamentFilter: filter))
                }
            }
        )
        return AdaptiveSegmentedPicker { isMenu in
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
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private func toolbarContent(state: BooksUiStateSuccess) -> some ToolbarContent {
        ToolbarItemGroup(placement: .trailingBar) {
            // The system search field takes no button of its own, so the microphone sits beside the menus while
            // the search is empty, as the design's in-field button does.
            if state.searchQuery.isEmpty, BooksVoiceRecognizer.isAvailable(languageTag: strings.localization.appLanguageTag) {
                Button {
                    onEvent(BooksUiEventOnVoiceSearchClick.shared)
                } label: {
                    Label(strings.text("voice_search"), systemImage: "mic")
                }
            }
            filterMenu(state: state)
            viewOptionsMenu(state: state)
        }
    }

    private func filterMenu(state: BooksUiStateSuccess) -> some View {
        let isFiltering = state.filterOptions.contains { $0.isSelected }
        return Menu {
            ForEach(state.filterOptions, id: \.type) { option in
                if let kind = BookFilterKind(option.type) {
                    Toggle(isOn: Binding(
                        get: { option.isSelected },
                        set: { _ in onEvent(BooksUiEventOnToggleFilter(filterType: option.type)) }
                    )) {
                        Label(strings.filterTitle(kind), systemImage: strings.filterSymbol(kind))
                    }
                }
            }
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
            Section(strings.text("sort_by")) {
                ForEach(BookSortOrder.entries, id: \.self) { order in
                    sortToggle(order: order, selectedOrder: state.sortOrder)
                }
            }
        } label: {
            Label(strings.text("view_options"), systemImage: BarSymbol.more)
        }
    }

    @ViewBuilder
    private func sortToggle(order: BookSortOrder, selectedOrder: BookSortOrder?) -> some View {
        if let kind = BookSortKind(order) {
            // Picking the selected order again clears it, back to the canonical order.
            Toggle(isOn: Binding(
                get: { order == selectedOrder },
                set: { _ in onEvent(BooksUiEventOnSortOrderSelect(sortOrder: order)) }
            )) {
                Label(strings.sortTitle(kind), systemImage: strings.sortSymbol(kind))
            }
        }
    }
}

#if os(macOS)
extension Notification.Name {
    static let booksGridLargerCards = Notification.Name("BooksGridLargerCards")
    static let booksGridSmallerCards = Notification.Name("BooksGridSmallerCards")
}
#endif
