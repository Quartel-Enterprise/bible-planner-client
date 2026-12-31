import Shared
import SwiftUI

/// A book: its reading progress, its synopsis and group, and its chapters, each opening the reader.
struct BookDetailsView: View {
    let model: BookDetailsScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookName = ""
    @State private var groupTitle = ""
    @State private var synopsis = ""
    @State private var coverScroll = BookCoverScroll()
    /// Whether the page has its cover at the top. Its files may come while the person already reads further down, where
    /// a cover pushing everything would lose their place: it waits for them to be back at the top.
    @State private var showsCover = false
    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif

    /// An iPhone on its side.
    private var isShort: Bool {
        #if os(iOS)
        verticalSizeClass == .compact
        #else
        false
        #endif
    }

    /// On the Mac a book beside the Books list leaves the window's toolbar to the list and draws its own header.
    private var showsBarItems: Bool {
        #if os(macOS)
        !model.isBesideList
        #else
        true
        #endif
    }

    var body: some View {
        let strings = BookDetailsText(localization: localization, bookName: bookName, groupTitle: groupTitle)
        let success = model.state as? BookDetailsUiStateSuccess
        let picture = success.flatMap(coverPicture)
        let hasCover = picture.map { !CoverAvailability.shared.isMissing($0.key) } ?? false
        let showsCover = hasCover && (showsCover || coverScroll.isAtTop)
        let shownPicture = showsCover ? picture : nil
        // An iPhone on its side has no height for a cover over its bar: it is a row of the page there. A Mac window's
        // toolbar never has it under.
        let isCoverOverBar = shownPicture != nil && !isShort && coverBar != .window
        Group {
            if let success {
                BookDetailsList(
                    state: success,
                    synopsis: synopsis,
                    strings: strings,
                    episodes: BookEpisodesSection(model: model.episodes, localization: localization),
                    picture: shownPicture,
                    coverScroll: coverScroll,
                    coverBar: coverBar,
                    isShort: isShort,
                    onEvent: model.send
                )
                .background {
                    if let picture, !hasCover {
                        CoverAwaiter(cover: picture.key)
                    }
                }
            } else {
                BookDetailsSkeleton(label: strings.text("loading"))
            }
        }
        #if os(macOS)
        // While the book loads too, so it can always be closed.
        .safeAreaInset(edge: .top, spacing: 0) {
            if model.isBesideList {
                BookPaneHeader(
                    isFavorite: success?.isFavorite,
                    isOverCover: isCoverOverBar,
                    strings: strings,
                    onEvent: model.send
                )
            }
        }
        #endif
        .onChange(of: showsCover, initial: true) { _, showsCover in
            self.showsCover = showsCover
        }
        .pageBar { bar in
            bar
                .navigationTitle(strings.bookName)
                .inlineNavigationTitle()
                .coverUnderNavigationBar(isCoverOverBar)
                .toolbar {
                    if showsBarItems {
                        ToolbarItem(placement: .leadingBar) {
                            Button {
                                model.send(BookDetailsUiEventOnBackClick.shared)
                            } label: {
                                Image(systemName: model.isBesideList ? "xmark" : "chevron.backward")
                                    .floatsOverCover(isCoverOverBar)
                                    .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame in
                                        coverScroll.backButton = frame
                                    }
                            }
                            .accessibilityLabel(strings.text(model.isBesideList ? "close" : "back"))
                        }
                        ToolbarItem(placement: .trailingBar) {
                            if let success {
                                BookFavoriteButton(
                                    isFavorite: success.isFavorite,
                                    isOverCover: isCoverOverBar,
                                    strings: strings,
                                    onEvent: model.send
                                )
                            }
                        }
                        #if os(macOS)
                        if let shownPicture, coverScroll.isFolded {
                            BookCoverToolbarItem(picture: shownPicture)
                        }
                        #endif
                    }
                }
        }
        .environment(\.locale, localization.locale)
        .task(id: success?.id.name) {
            guard let success else { return }
            let id = success.id
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let name = try? await NativeBookNames.shared.loadBookName(bookId: id) {
                bookName = name
            }
            if let title = try? await NativeBookNames.shared.loadGroupTitle(group: success.bookGroup) {
                groupTitle = title
            }
            do {
                synopsis = try await NativeBookNames.shared.loadSynopsis(bookId: id)
            } catch {
                dlog("Failed to load the synopsis of \(id.name): \(error)", tag: "BOOK_DETAILS")
            }
        }
    }
}

private extension BookDetailsView {
    var coverBar: BookCoverGeometry.Bar {
        #if os(macOS)
        model.isBesideList ? .pane(height: BookPaneHeader.heightOverCover) : .window
        #else
        .navigation(backButton: nil)
        #endif
    }

    func coverPicture(of state: BookDetailsUiStateSuccess) -> BookCoverPicture? {
        state.cover.map {
            BookCoverPicture(
                key: BookCoverPicture.key(of: state.id),
                state: $0,
                isAnimated: state.areCoverAnimationsEnabled
            )
        }
    }
}

private extension View {
    /// Leaves the bar to the cover behind it, which draws the bar's background and title itself once it folds.
    @ViewBuilder
    func coverUnderNavigationBar(_ isCoverOverBar: Bool) -> some View {
        #if os(iOS)
        toolbar(removing: isCoverOverBar ? .title : nil)
            .toolbarBackgroundVisibility(isCoverOverBar ? .hidden : .automatic, for: .navigationBar)
        #else
        self
        #endif
    }

    /// A round background for a bar's button on the cover, in its label so all of it can be pressed. Liquid Glass gives a
    /// navigation bar's buttons theirs.
    @ViewBuilder
    func floatsOverCover(_ isOverCover: Bool) -> some View {
        #if os(iOS)
        if #available(iOS 26.0, *) {
            self
        } else if isOverCover {
            frame(width: 36, height: 36)
                .background(.regularMaterial, in: Circle())
        } else {
            self
        }
        #else
        if isOverCover {
            frame(width: 28, height: 28)
                .background(.regularMaterial, in: Circle())
                .contentShape(Circle())
        } else {
            self
        }
        #endif
    }
}

/// Marks the book as a favorite or not, in the toolbar and in the Mac's header beside the Books list.
private struct BookFavoriteButton: View {
    let isFavorite: Bool
    var isOverCover = false
    let strings: BookDetailsText
    let onEvent: (any BookDetailsUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(BookDetailsUiEventOnToggleFavorite.shared)
        } label: {
            Image(systemName: isFavorite ? "heart.fill" : "heart")
                .foregroundStyle(isFavorite ? Color.accentColor : Color.primary)
                .contentTransition(.symbolEffect(.replace))
                .floatsOverCover(isOverCover)
        }
        .accessibilityLabel(strings.text("favorite"))
        .accessibilityAddTraits(isFavorite ? [.isSelected] : [])
    }
}

#if os(macOS)
/// The book's header beside the Books list on the Mac, where the window's toolbar stays the list's: its name, the
/// favorite button once the book loaded, and the close button.
private struct BookPaneHeader: View {
    let isFavorite: Bool?
    /// Then its buttons float on the cover, which shows the name in their row once it folds.
    let isOverCover: Bool
    let strings: BookDetailsText
    let onEvent: (any BookDetailsUiEvent) -> Void

    static let heightOverCover: CGFloat = 52

    var body: some View {
        if isOverCover {
            HStack(spacing: 8) {
                Spacer(minLength: 0)
                buttons
            }
            .buttonStyle(.borderless)
            .padding(.horizontal, 12)
            .frame(height: Self.heightOverCover)
        } else {
            HStack(spacing: 12) {
                Text(strings.bookName)
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                Spacer(minLength: 8)
                buttons
            }
            .buttonStyle(.borderless)
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(.bar)
        }
    }

    @ViewBuilder
    private var buttons: some View {
        if let isFavorite {
            BookFavoriteButton(
                isFavorite: isFavorite,
                isOverCover: isOverCover,
                strings: strings,
                onEvent: onEvent
            )
        }
        Button {
            onEvent(BookDetailsUiEventOnBackClick.shared)
        } label: {
            Image(systemName: "xmark")
                .floatsOverCover(isOverCover)
        }
        .accessibilityLabel(strings.text("close"))
    }
}

/// The folded cover beside the window's back button.
private struct BookCoverToolbarItem: ToolbarContent {
    let picture: BookCoverPicture

    var body: some ToolbarContent {
        if #available(macOS 26.0, *) {
            ToolbarItem(placement: .navigation) { thumbnail }
                .sharedBackgroundVisibility(.hidden)
        } else {
            ToolbarItem(placement: .navigation) { thumbnail }
        }
    }

    private var thumbnail: some View {
        let size = BookCoverGeometry.thumbnailSize
        return picture.cover(isPaused: true)
            .frame(width: size.width, height: size.height)
            .overlay(alignment: .bottomTrailing) { picture.check(size: 13, padding: 2) }
            .clipShape(RoundedRectangle(cornerRadius: 9, style: .continuous))
    }
}
#endif

/// Keeps the chapters grid and the synopsis from stretching across a wide iPad screen.
private let bookDetailsMaxWidth: CGFloat = 760

private struct BookDetailsList: View {
    let state: BookDetailsUiStateSuccess
    let synopsis: String
    let strings: BookDetailsText
    /// The book's series of episodes, between the synopsis and the chapters.
    let episodes: BookEpisodesSection
    /// Nil where the page has no cover, and shows its progress card.
    let picture: BookCoverPicture?
    let coverScroll: BookCoverScroll
    let coverBar: BookCoverGeometry.Bar
    /// An iPhone on its side: the chapters stand beside the progress and the synopsis, which would fill the short
    /// screen by themselves.
    let isShort: Bool
    let onEvent: (any BookDetailsUiEvent) -> Void

    private static let collapsedSynopsisLines = 4
    private static let cardSpacing: CGFloat = 28
    private static let columnMargin: CGFloat = 16

    @State private var isSynopsisTruncated = false
    @State private var page = BookCoverPage()
    @State private var cardPlace: ClosedRange<CGFloat>?
    /// The margin a list keeps over its first row, which each system sets on its own.
    @State private var rowOffset: CGFloat = 0

    private var isWide: Bool {
        BookCoverGeometry.isWide(width: page.width)
    }

    var body: some View {
        // Why: a real container, not a Group, which hands its modifiers to each branch: the alert would then belong to
        // the list that turning an iPhone removes, and come back on the other one with a confirm button that does
        // nothing.
        ZStack {
            if isShort {
                HStack(spacing: 0) {
                    List {
                        if let picture {
                            shortCoverSection(picture)
                        }
                        progressSection
                        synopsisSection
                        episodes
                    }
                    .scrollsCovers()
                    .reportsScroll(to: coverScroll)
                    List {
                        chaptersSection
                    }
                }
                .compactListSections(true)
            } else {
                List {
                    if picture != nil {
                        coverRow
                    } else {
                        progressSection
                    }
                    synopsisSection
                    episodes
                    chaptersSection
                }
                .foldsCover(coverScroll, isEnabled: picture != nil, drawsBar: coverBar != .window)
            }
        }
        .groupedList()
        // Not where the two columns already share the width.
        .readableColumn(maxWidth: bookDetailsMaxWidth, isEnabled: !isShort)
        .onGeometryChange(for: BookCoverPage.self) { proxy in
            BookCoverPage(proxy)
        } action: { page in
            self.page = page
        }
        .overlay {
            if let picture, !isShort {
                BookCoverHeader(
                    picture: picture,
                    bookName: strings.bookName,
                    readCount: strings.coverReadCount(read: state.readChaptersCount, total: state.totalChaptersCount),
                    scroll: coverScroll
                )
                .ignoresSafeArea(edges: .top)
            }
        }
        .onChange(of: isWide) { _, isWide in
            if !isWide { cardPlace = nil }
        }
        // Turned back upright, the page is a new list, at its top.
        .onChange(of: isShort) { coverScroll.update(scrolled: 0) }
        .onChange(of: geometry, initial: true) { _, geometry in
            coverScroll.update(geometry: geometry)
        }
        .alert(strings.text("unmark_all_title"), isPresented: unmarkAllAlertBinding) {
            Button(strings.text("cancel"), role: .cancel) {
                onEvent(BookDetailsUiEventOnUnmarkAllDismiss.shared)
            }
            Button(strings.text("unmark_all_confirm"), role: .destructive) {
                onEvent(BookDetailsUiEventOnUnmarkAllConfirm.shared)
            }
        } message: {
            Text(strings.unmarkAllMessage(chapters: state.totalChaptersCount))
        }
        .animation(.default, value: state.isSynopsisExpanded)
    }

    /// The shared state says when to ask, and each button answers it: nothing is read from the alert closing, since
    /// SwiftUI doesn't say whether it closes before or after it runs a button's action, and a confirm must never
    /// count as a dismissal too. Escape and the Mac's cancel key run the Cancel button.
    private var unmarkAllAlertBinding: Binding<Bool> {
        Binding(get: { state.isConfirmingUnmarkAll }, set: { _ in })
    }

    // MARK: Cover

    private var geometry: BookCoverGeometry? {
        guard picture != nil, !isShort, page.width > 0 else { return nil }
        let card = isWide ? card : nil
        // Until its card has a place, a wide page would start with a cover from edge to edge.
        guard !isWide || card != nil else { return nil }
        return BookCoverGeometry(
            bar: placedBar,
            width: page.width,
            top: page.top,
            cardTop: page.top + rowOffset,
            card: card
        )
    }

    /// The card's place across the page. Its row says it, unless the page was widened with that row scrolled away: then
    /// a card in the list's column stands for it, since the bar still needs its thumbnail and its name.
    private var card: ClosedRange<CGFloat>? {
        if let cardPlace, cardPlace.lowerBound < cardPlace.upperBound {
            return (cardPlace.lowerBound - page.left) ... (cardPlace.upperBound - page.left)
        }
        guard !coverScroll.isAtTop else { return nil }
        let left = max((page.width - bookDetailsMaxWidth) / 2, 0) + Self.columnMargin
        let width = min((page.width - 2 * left - Self.cardSpacing) / 2, BookCoverGeometry.cardMaxWidth)
        return left ... (left + width)
    }

    /// The bar with the place of its back button in the page, dropped if it isn't in the bar.
    private var placedBar: BookCoverGeometry.Bar {
        guard case .navigation = coverBar, let button = coverScroll.backButton else { return coverBar }
        let center = CGPoint(x: button.midX - page.left, y: button.midY - (page.contentTop - page.top))
        let isInBar = (0 ... page.top).contains(center.y) && (0 ... page.width / 2).contains(center.x)
        return .navigation(backButton: isInBar ? center : nil)
    }

    /// The room the cover stands over, which scrolls with the page, and what the page says of it.
    /// Not in a section of its own: the Mac's list gives each one a header that stays under the bar, empty or not.
    @ViewBuilder
    private var coverRow: some View {
        if isWide {
            HStack(spacing: Self.cardSpacing) {
                Color.clear
                    .aspectRatio(BookCoverGeometry.cardRatio, contentMode: .fit)
                    .frame(maxWidth: BookCoverGeometry.cardMaxWidth)
                    .measuresRowOffset($rowOffset, page: page, scroll: coverScroll)
                    .onGeometryChange(for: ClosedRange<CGFloat>.self) { proxy in
                        let frame = proxy.frame(in: .global)
                        return frame.minX ... frame.maxX
                    } action: { place in
                        cardPlace = place
                    }
                VStack(alignment: .leading, spacing: 4) {
                    coverTitle
                    coverProgress
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .coverRow()
            // A row of its own: it comes a moment after the card, and on the Mac the card's row wouldn't grow for it.
            if !state.coverPassages.isEmpty, !strings.bookName.isEmpty {
                coverPassages
                    .padding(.top, 8)
                    .coverRow()
            }
        } else {
            VStack(alignment: .leading, spacing: 0) {
                Color.clear
                    .frame(height: max((geometry?.range ?? 0) - rowOffset, 0))
                    .measuresRowOffset($rowOffset, page: page, scroll: coverScroll)
                VStack(alignment: .leading, spacing: 4) {
                    coverPassages
                    coverTitle
                }
                .padding(.top, 14)
                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
                    coverScroll.headingHeight = height
                }
                coverProgress
                    .padding(.top, 2)
            }
            .coverRow()
        }
    }

    private var coverTitle: some View {
        Text(strings.bookName)
            .font(.largeTitle.bold())
            .accessibilityAddTraits(.isHeader)
    }

    private var coverProgress: some View {
        BookReadingProgress(
            state: state,
            count: Text(strings.coverReadCount(read: state.readChaptersCount, total: state.totalChaptersCount))
                .foregroundStyle(.secondary)
        )
    }

    private var coverPassages: some View {
        BookCoverPassages(references: state.coverPassages.map(\.reference), strings: strings) { reference in
            onEvent(BookDetailsUiEventOnCoverPassageClick(reference: reference))
        }
    }

    /// The bar keeps the book's name and the progress its card: the short page has room for neither a second time.
    private func shortCoverSection(_ picture: BookCoverPicture) -> some View {
        Section {
            VStack(alignment: .leading, spacing: 10) {
                picture.cover()
                    .aspectRatio(BookCoverGeometry.cardRatio, contentMode: .fit)
                    .overlay(alignment: .bottomTrailing) { picture.check(size: 28, padding: 10) }
                    .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                coverPassages
            }
            .coverRow()
        }
    }

    // MARK: Progress

    private var progressSection: some View {
        Section(strings.text("reading_progress")) {
            BookReadingProgress(
                state: state,
                count: Text(strings.readCount(read: state.readChaptersCount, total: state.totalChaptersCount))
                    .font(.title3.weight(.semibold))
            )
            .padding(.vertical, 4)
        }
    }

    // MARK: Synopsis

    private var synopsisSection: some View {
        Section {
            Text(synopsis)
                .foregroundStyle(.secondary)
                .lineLimit(state.isSynopsisExpanded ? nil : Self.collapsedSynopsisLines)
                .lineLimitTruncation(text: synopsis, font: .body, isTruncated: $isSynopsisTruncated)
            // Why: a synopsis that fits in the collapsed lines has nothing more to show.
            if isSynopsisTruncated || state.isSynopsisExpanded {
                Button(state.isSynopsisExpanded ? strings.text("show_less") : strings.text("show_more")) {
                    onEvent(BookDetailsUiEventOnToggleSynopsisExpanded.shared)
                }
            }
        } header: {
            HStack {
                Text(strings.text("synopsis"))
                Spacer(minLength: 8)
                Text(strings.groupTitle)
                    .font(.caption.weight(.semibold))
                    .textCase(nil)
                    // Neutral: the group is a label, not state, and the screen's tint belongs to what was read.
                    .foregroundStyle(.secondary)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 3)
                    .background(.fill.tertiary, in: Capsule())
            }
        }
    }

    // MARK: Chapters

    private var chaptersSection: some View {
        Section {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 48), spacing: 8)], spacing: 8) {
                ForEach(state.chapters, id: \.number) { chapter in
                    ChapterCell(
                        chapter: chapter,
                        strings: strings,
                        action: { onEvent(BookDetailsUiEventOnChapterClick(chapterNumber: chapter.number)) }
                    )
                }
            }
            .padding(.vertical, 4)
        } header: {
            HStack {
                Text(strings.text("chapters"))
                Spacer(minLength: 8)
                // The ViewModel marks the book at once and asks before unmarking it (`isConfirmingUnmarkAll`).
                Button(strings.toggleAllTitle(areAllChaptersRead: state.areAllChaptersRead)) {
                    onEvent(BookDetailsUiEventOnToggleAllChapters.shared)
                }
                .font(.footnote.weight(.semibold))
                .textCase(nil)
            }
        }
    }
}

/// A chapter of the book: its number, tinted with a check mark once read.
private struct ChapterCell: View {
    let chapter: BookChapterModel
    let strings: BookDetailsText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            // Why: the square takes the column's width from the shape. A text given a flexible width and an aspect
            // ratio keeps its own small size inside a lazy grid, which offers its cells no height.
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(chapter.isRead ? Color.accentColor.opacity(0.15) : Color(uiColor: .tertiarySystemFill))
                .aspectRatio(1, contentMode: .fit)
                .overlay {
                    Text("\(chapter.number)")
                        .font(.body.weight(.medium).monospacedDigit())
                        .foregroundStyle(chapter.isRead ? Color.accentColor : Color.primary)
                        // The square doesn't grow with the text, so a large text size shrinks to fit it.
                        .lineLimit(1)
                        .minimumScaleFactor(0.5)
                        .padding(.horizontal, 4)
                }
                .overlay(alignment: .topTrailing) {
                    if chapter.isRead {
                        Image(systemName: "checkmark")
                            .font(.system(size: 9, weight: .bold))
                            .foregroundStyle(Color.accentColor)
                            .padding(5)
                            .transition(.scale.combined(with: .opacity))
                    }
                }
                .contentShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .buttonStyle(.plain)
        .animation(.default, value: chapter.isRead)
        .accessibilityLabel(Text("\(chapter.number)"))
        .accessibilityValue(chapter.isRead ? strings.text("chapter_read") : strings.text("chapter_unread"))
    }
}

/// The book while it loads: its progress, its synopsis and its chapters.
private struct BookDetailsSkeleton: View {
    let label: String

    var body: some View {
        SkeletonPage(label: label, maxWidth: bookDetailsMaxWidth, spacing: 22) {
            SkeletonBlock(height: 110, cornerRadius: GroupedCard.cornerRadius)
            SkeletonBlock(height: 170, cornerRadius: GroupedCard.cornerRadius)
            SkeletonBlock(height: 260, cornerRadius: GroupedCard.cornerRadius)
        }
    }
}
