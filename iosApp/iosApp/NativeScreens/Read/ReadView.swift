import Shared
import SwiftUI

/// A Bible chapter, or several in vertical reading: the text, its verse selection and notes, the chapter's read
/// state and the way to the chapters around it, and listening to it.
struct ReadView: View {
    let model: ReadScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = ReadText(localization: localization, bookNames: bookNames)
        Group {
            if let state = model.state {
                // Flattened here, where only a new reader state rebuilds them: neither scrolling nor listening does.
                let rows = (state.content as? ReadContentUiStateSuccess).map {
                    ReadRow.rows(state: state, chapters: $0.chapters)
                } ?? []
                ReadContent(
                    model: model,
                    state: state,
                    rows: rows,
                    strings: strings,
                    listeningStrings: ListeningText(localization: localization, bookNames: bookNames),
                    studyStrings: StudyText(localization: localization, bookNames: bookNames)
                )
            } else {
                ReadSkeleton(label: strings.text("loading"), maxWidth: readingColumnMaxWidth)
            }
        }
        .environment(\.locale, localization.locale)
        .reportsShown { isShown in
            model.send(ReadUiEventOnShownChange(isShown: isShown))
            model.sendListening(ReadListeningUiEventOnShownChange(isShown: isShown))
        }
        .task {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let names = try? await NativeBookNames.shared.load() {
                bookNames = names
            }
        }
    }
}

/*
 * Listening changes with every word read, so this view never reads `model.listening` in its body: the views that
 * draw listening (the bottom stack, the overlay, the rows, the follower) each read it themselves, and only they
 * update while a chapter plays.
 */
private struct ReadContent: View {
    let model: ReadScreenModel
    let state: ReadUiState
    let rows: [ReadRow]
    let strings: ReadText
    let listeningStrings: ListeningText
    let studyStrings: StudyText

    /// The appearance settings' text size scaled by Dynamic Type, as a percentage.
    @ScaledMetric(relativeTo: .body) private var typeScale: CGFloat = 100
    #if os(iOS)
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif
    @State private var scroll = ReaderScroll()
    @State private var flash = ReadVerseFlash()
    @State private var hoverScrolls = ReadHoverScrolls()
    @State private var faces = ReaderFaces()
    @State private var follow = ReadListeningFollow()
    @State private var rulerBand = ReadingRulerBand()
    @State private var fold = ReaderFold()
    @State private var noteMargin = ReadNoteMarginModel()
    @State private var noteMarginColumns: ReadNoteMarginColumns?
    #if os(iOS)
    /// Where the fold of an open iPhone Duo crosses the reader, which it does only with the study pane closed.
    @State private var verticalFold: CGRect?
    @State private var readerWidth: CGFloat = 0
    #endif
    /// Where the words on screen are, for the touches that select a phrase.
    @State private var placements = VerseTextPlacements()
    /// The height of what floats at the bottom of the text (the listening overlay, the day's banner), zero with none.
    @State private var bottomOverlayHeight: CGFloat = 0
    /// The height of the notices about phrases alone, zero with none.
    @State private var phraseNoticesHeight: CGFloat = 0

    var body: some View {
        let style = ReadTextStyle(
            fontSize: CGFloat(state.settings.fontSizeSp) * typeScale / 100,
            design: ReaderFontKind(name: state.settings.font.name).design,
            faces: faces
        )
        text(style: style)
            #if os(iOS)
            // Why: `marginPageInset` grows with `readerWidth`, so the width measured is the room the reader is given, never
            // its content's: content wider than that would widen the inset, which would widen the content, without end.
            .frame(minWidth: 0, maxWidth: .infinity, alignment: .leading)
            .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { readerWidth = $0 }
            .background { ReadFoldReader(fold: $verticalFold) }
            #endif
            // Laid out wide only the text dims: under the listening overlay and inside the safe area, so the
            // navigation bar, the mini player and the pane beside the reader stay lit.
            .overlay {
                if isPaneRulerShown {
                    ruler(style: style, layout: .pane(showsGrip: Self.showsRulerGrip))
                        .padding(.trailing, marginPageInset)
                }
            }
            .rulerPointerFollow(
                isEnabled: isPaneRulerShown,
                bandHeight: ReadingRulerBand.height(lineHeight: style.lineHeight, lines: Int(state.settings.rulerLines)),
                band: $rulerBand
            )
            .overlay(alignment: .bottom) {
                VStack(spacing: 0) {
                    ReadListeningOverlay(
                        model: model,
                        state: state,
                        rows: rows,
                        strings: listeningStrings,
                        follow: $follow
                    )
                    ReadPhraseNotices(
                        highlightedStroke: state.phraseHighlightNotice?.strokeNumber,
                        isHintShown: state.isPhraseHintShown,
                        strings: strings,
                        onEvent: model.send
                    )
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { phraseNoticesHeight = $0 }
                    if let banner = model.dayCompletionBanner {
                        DayCompletionBannerView(model: banner, localization: strings.localization)
                            .id(ObjectIdentifier(banner))
                            .padding(.top, 12)
                            .transition(.move(edge: .bottom).combined(with: .opacity))
                    }
                }
                .frame(maxWidth: readingColumnMaxWidth)
                // Only kept while the wide ruler is shown, which lifts its bar by it: this view doesn't follow
                // listening otherwise, and the height changes only as a notice comes or goes, not as words are read.
                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
                    let shownHeight = isPaneRulerShown ? height : 0
                    if shownHeight != bottomOverlayHeight {
                        bottomOverlayHeight = shownHeight
                    }
                }
                .padding(.horizontal, 14)
                .padding(.bottom, 12)
                .padding(.trailing, marginPageInset)
                .animation(.snappy, value: model.dayCompletionBanner.map { ObjectIdentifier($0) })
                .modifier(ReaderBarsDrop(scroll: scroll))
            }
            .overlay(alignment: .bottomTrailing) {
                if isPaneRulerShown {
                    // Above the listening chip, the finish offer and the day's banner while one shows.
                    rulerBar
                        .padding(.bottom, bottomOverlayHeight)
                        .padding(.trailing, marginPageInset)
                        .animation(.snappy, value: bottomOverlayHeight)
                }
            }
            // Turning the ruler on again starts the band under the top of the text.
            .onChange(of: state.settings.isRulerEnabled) { _, _ in
                rulerBand.offset = nil
            }
            .pageBar { bar in
                bar
                    .navigationTitle(isTitleShown ? visibleChapterTitle : "")
                    .inlineNavigationTitle()
                    .toolbar { toolbarContent }
            }
            .modifier(ReaderBarsWithoutSystemMinimization())
            .safeAreaInset(edge: .bottom, spacing: 0) {
                ReadBottomStack(
                    model: model,
                    header: state.header,
                    showsBottomBar: showsBottomBar,
                    scroll: scroll,
                    strings: strings,
                    listeningStrings: listeningStrings,
                    onPlayerStopped: { follow.isFollowing = true }
                )
                .padding(.trailing, marginPageInset)
            }
            .overlay {
                if state.settings.isRulerEnabled, !model.isWide {
                    // Below the navigation bar, so the band starts over the text rather than under the bar; over
                    // the bottom bar, which an iPhone held upright dims with the text.
                    ruler(style: style, layout: .phone)
                        .ignoresSafeArea(edges: .bottom)
                }
            }
            .background {
                if isPaneRulerShown {
                    ReadingRulerKeys(
                        lineHeight: style.lineHeight,
                        band: $rulerBand,
                        onDismiss: { model.send(ReadUiEventOnRulerDismissClick.shared) }
                    )
                }
            }
            .overlay(alignment: .top) {
                ReaderBarsFollower(model: model, scroll: scroll)
            }
            .onChange(of: hidesBarsOnScroll) { _, hides in
                if !hides {
                    scroll.showBars()
                }
            }
            .readsReaderFold($fold)
            #if os(iOS)
            .endsTextSelectionOnTap()
            #endif
            .onChange(of: visibleChapter, initial: true) { _, chapter in
                model.reportVisibleChapter(chapter)
            }
            .background {
                ReaderSidePanelLink(model: model)
            }
            .task(id: state.settings.font.name) {
                await loadFaces(fontName: state.settings.font.name)
            }
    }

    // MARK: Ruler

    /// Laid out wide the ruler lights the text of a loaded chapter only; there is nothing to light while it loads.
    private var isPaneRulerShown: Bool {
        state.settings.isRulerEnabled && model.isWide && state.content is ReadContentUiStateSuccess
    }

    /// A Mac's pointer moves the band, so it has no grip; an iPad has both, since it may have no pointer.
    private static var showsRulerGrip: Bool {
        #if os(macOS)
        false
        #else
        true
        #endif
    }

    private func ruler(style: ReadTextStyle, layout: ReadingRulerOverlay.Layout) -> some View {
        GeometryReader { proxy in
            ReadingRulerOverlay(
                lineHeight: style.lineHeight,
                lines: Int(state.settings.rulerLines),
                layout: layout,
                strings: strings,
                band: $rulerBand,
                barLift: bottomOverlayHeight,
                foldRange: fold.range(in: proxy.frame(in: .global)),
                staysAboveFold: fold.isHalfOpen,
                onDismiss: { model.send(ReadUiEventOnRulerDismissClick.shared) }
            )
        }
    }

    /// The ruler's controls on a wide reader.
    private var rulerBar: some View {
        ReadingRulerBar(
            lines: Int(state.settings.rulerLines),
            strings: strings,
            onLinesStep: { model.send(ReadUiEventOnRulerLinesStep(delta: Int32($0))) },
            onDismiss: { model.send(ReadUiEventOnRulerDismissClick.shared) }
        )
        .padding(16)
    }

    // MARK: Text

    @ViewBuilder
    private func text(style: ReadTextStyle) -> some View {
        if let success = state.content as? ReadContentUiStateSuccess {
            chapters(success.chapters, style: style)
        } else if let error = state.content as? any ReadContentUiStateError {
            ReadErrorView(header: state.header, error: error, strings: strings, onEvent: model.send)
                .padding(.trailing, marginPageInset)
        } else {
            ReadSkeleton(label: strings.text("loading"), maxWidth: readingColumnMaxWidth)
                .padding(.trailing, marginPageInset)
        }
    }

    private func chapters(_ chapters: [ReadChapterUiModel], style: ReadTextStyle) -> some View {
        // The grip rides on the edge of the text; the Mac, whose band follows the pointer, has none to make room for.
        let horizontalPadding: CGFloat = state.settings.isRulerEnabled && Self.showsRulerGrip ? 32 : 20
        return ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 0) {
                    ForEach(rows) { row in
                        rowView(row, chapters: chapters, style: style)
                            .modifier(noteMarginRow(row))
                            // On each row and not on the list, whose rows have to be as wide as the reader for
                            // `ReaderScrollPosition` to keep them in place as the window changes.
                            .modifier(textColumn(horizontalPadding: horizontalPadding))
                    }
                }
                .scrollTargetLayout()
                .background {
                    OutsideTextTapArea { point in
                        #if os(macOS)
                        // Not from a heading's own tap, whose double click selects a word of it.
                        NSApp.endTextSelection()
                        #endif
                        sendOutsideTextClick(at: point)
                    }
                }
                #if os(iOS)
                .coordinateSpace(.named(ReadNoteMarginLayer.space))
                .overlay(alignment: .topLeading) {
                    if let columns = shownNoteMarginColumns {
                        ReadNoteMarginLayer(
                            margin: noteMargin,
                            columns: columns,
                            strings: VerseNoteText(localization: strings.localization)
                        )
                        .padding(.leading, columns.leading + columns.textWidth + columns.gap)
                    }
                }
                #endif
                // Outside the margins, which a handle at a line's end reaches into.
                .readPhraseGestures(placements: placements, selection: state.phraseSelection, onEvent: model.send)
                // The chapter's end scrolls clear of the ruler's floating bar, and of the hint, which stays until closed.
                .padding(
                    .bottom,
                    16 + (isPaneRulerShown ? ReadingRulerOverlay.barReserve + bottomOverlayHeight : phraseNoticesHeight)
                )
            }
            .modifier(ReaderScrollPosition(scroll: scroll))
            #if os(macOS)
            .onGeometryChange(for: ReadNoteMarginColumns?.self) { geometry in
                ReadNoteMarginColumns(
                    readerWidth: geometry.size.width,
                    textWidth: readingColumnMaxWidth,
                    textInset: horizontalPadding
                )
            } action: { noteMarginColumns = $0 }
            #else
            .onChange(of: writableMarginColumns(textInset: horizontalPadding), initial: true) { _, columns in
                noteMarginColumns = columns
            }
            #endif
            .background {
                ReadNoteMarginRoomKeeper(
                    model: model,
                    margin: noteMargin,
                    isTurnedOff: isNoteMarginTurnedOff,
                    hasPlace: hasNoteMarginPlace(textInset: horizontalPadding),
                    textWidth: readingColumnMaxWidth,
                    textInset: horizontalPadding
                )
            }
            .onChange(of: noteMarginRequest(chapters)) { _, _ in showNoteMargin(chapters) }
            .onAppear {
                #if os(iOS)
                noteMargin.onWritingChange = placements.pencilStroke.noteWritingDidChange
                #endif
                showNoteMargin(chapters)
            }
            .onDisappear { noteMargin.hide() }
            .onScrollGeometryChange(for: ReaderBarsOnScroll.Metrics.self) { geometry in
                ReaderBarsOnScroll.Metrics(
                    offset: geometry.contentOffset.y,
                    topInset: geometry.contentInsets.top,
                    // The container's size leaves the insets out.
                    maxOffset: geometry.contentSize.height - geometry.containerSize.height
                        - geometry.contentInsets.top,
                    // Vertical reading has no bar to bring back: each chapter ends with its own button.
                    endsInBar: showsBottomBar
                )
            } action: { old, new in
                guard hidesBarsOnScroll else { return }
                // Why: only the reader's own scroll hides the bars, not listening following its verse or a chapter
                // loading above the text.
                scroll.onScroll(from: old, to: new, isUserScrolling: follow.isUserScrolling)
            }
            // A low threshold, so a verse taller than the screen still counts as in view.
            .onScrollTargetVisibilityChange(idType: ReadItemID.self, threshold: 0.05) { ids in
                follow.visibleIDs = Set(ids)
                // The list may report what it shows only after it settled, so a pending check runs again on it.
                if follow.isCheckPending, !follow.isUserScrolling {
                    follow.isCheckPending = false
                    follow.checkInView(model.listeningVerseID(in: state))
                }
            }
            .onScrollPhaseChange { oldPhase, newPhase in
                follow.isUserScrolling = newPhase.isScrolling && newPhase != .animating
                if newPhase.isScrolling, !oldPhase.isScrolling { hoverScrolls.count += 1 }
                #if os(iOS)
                if newPhase == .interacting { noteMargin.endWriting() }
                #endif
                // Only the reader's own scroll stops following, once it settles with the verse out of view.
                if newPhase == .idle, oldPhase == .interacting || oldPhase == .decelerating {
                    follow.checkInView(model.listeningVerseID(in: state))
                    follow.isCheckPending = true
                }
            }
            .environment(hoverScrolls)
            .background {
                ReadListeningFollower(
                    model: model,
                    state: state,
                    pencilStroke: placements.pencilStroke,
                    follow: $follow,
                    noteMargin: noteMargin,
                    proxy: proxy
                )
            }
            .onChange(of: ReadFocusRequest(state: state, hasChapters: !chapters.isEmpty), initial: true) { _, request in
                position(for: request)
            }
        }
    }

    // MARK: Note margin

    /// The margin has no place beside the study pane, nor under the ruler, which dims the text around its band; and
    /// with the note marks off the reader shows no note at all. On an open iPhone Duo it is a page of its own, which
    /// stays: the ruler dims the text's side alone, and that half would be empty without it.
    private var isNoteMarginTurnedOff: Bool {
        guard !state.isChapterStudyBeside else { return true }
        return !isMarginPageShown && (!state.settings.isNoteIconEnabled || state.settings.isRulerEnabled)
    }

    private var isNoteMarginOffered: Bool {
        noteMarginColumns != nil && !isNoteMarginTurnedOff
    }

    /// Where the margin is written on it is there from the start. On a Mac only once a chapter has notes: without any
    /// the text stays in the middle.
    private var shownNoteMarginColumns: ReadNoteMarginColumns? {
        #if os(macOS)
        isNoteMarginOffered && !noteMargin.chaptersWithNotes.isEmpty ? noteMarginColumns : nil
        #else
        isNoteMarginOffered ? noteMarginColumns : nil
        #endif
    }

    /// Whether the margin takes the right half of an open iPhone Duo.
    private var isMarginPageShown: Bool {
        #if os(iOS)
        verticalFold != nil && !state.isChapterStudyBeside
        #else
        false
        #endif
    }

    /// What the margin's page takes of the reader, for what belongs to the text alone.
    private var marginPageInset: CGFloat {
        #if os(iOS)
        isMarginPageShown ? verticalFold.map { max(readerWidth - $0.minX, 0) } ?? 0 : 0
        #else
        0
        #endif
    }

    #if os(iOS)
    private func writableMarginColumns(textInset: CGFloat) -> ReadNoteMarginColumns? {
        if let verticalFold {
            return ReadNoteMarginColumns(
                readerWidth: readerWidth,
                fold: verticalFold,
                textWidth: readingColumnMaxWidth,
                textInset: textInset
            )
        }
        return ReadNoteMarginColumns(readerWidth: readerWidth, textWidth: readingColumnMaxWidth)
    }
    #endif

    private func hasNoteMarginPlace(textInset: CGFloat) -> Bool {
        #if os(iOS)
        // Not `noteMarginColumns`, which follows a new width an update later.
        writableMarginColumns(textInset: textInset) != nil
        #else
        noteMarginColumns != nil
        #endif
    }

    private struct NoteMarginRequest: Equatable {
        let bibleVersionId: String?
        let rows: [ReadItemID]
    }

    /// What the margin follows, or nil while it isn't offered.
    private func noteMarginRequest(_ chapters: [ReadChapterUiModel]) -> NoteMarginRequest? {
        guard isNoteMarginOffered || noteMargin.isKeptWhileHidden else { return nil }
        return NoteMarginRequest(bibleVersionId: chapters.first?.chapter.bibleVersionId, rows: rows.map(\.id))
    }

    private func showNoteMargin(_ chapters: [ReadChapterUiModel]) {
        if isNoteMarginOffered || noteMargin.isKeptWhileHidden {
            noteMargin.show(chapters, rows: rows)
        } else {
            noteMargin.hide()
        }
    }

    private func noteMarginRow(_ row: ReadRow) -> some ViewModifier {
        ReadNoteMarginRow(row: row.id, margin: noteMargin, columns: shownNoteMarginColumns, strings: strings)
    }

    private func textColumn(horizontalPadding: CGFloat) -> some ViewModifier {
        ReadTextColumn(
            textWidth: readingColumnMaxWidth,
            horizontalPadding: horizontalPadding,
            margin: shownNoteMarginColumns
        )
    }

    private func isNoteInMargin(_ chapter: ReadChapterUiModel) -> Bool {
        shownNoteMarginColumns != nil && noteMargin.chaptersWithNotes.contains(ReadChapterKey(chapter))
    }

    private func headingHeightReporter(of row: ReadItemID) -> (CGFloat) -> Void {
        { noteMargin.setHeadingHeight($0, for: row) }
    }

    @ViewBuilder
    private func rowView(_ row: ReadRow, chapters: [ReadChapterUiModel], style: ReadTextStyle) -> some View {
        switch row.kind {
        case .loading:
            ProgressView()
                .frame(maxWidth: .infinity)
                .padding(.vertical, 32)
        case let .header(chapter):
            ReadListeningHeaderRow(
                model: model,
                chapter: chapter,
                faces: style.faces,
                // Vertical reading has no bottom bar, so each chapter offers its own listen button.
                isShortcutShown: state.settings.isVerticalReadingEnabled,
                strings: strings,
                listeningStrings: listeningStrings
            )
            .contentShape(Rectangle())
            .onOutsideTextTap(perform: sendOutsideTextClick)
            .onAppear {
                // Vertical reading loads the chapter before once the text's start shows; paged reading ignores it.
                if chapter === chapters.first, state.settings.isVerticalReadingEnabled {
                    model.send(ReadUiEventOnReachedStart.shared)
                }
            }
        case let .verse(chapter, verse):
            ReadListeningVerseRow(
                model: model,
                chapter: chapter,
                verse: verse,
                style: style,
                isNoteMarkShown: state.settings.isNoteIconEnabled,
                isNoteInMargin: isNoteInMargin(chapter),
                flashOpacity: flash.opacity(chapter: ReadChapterKey(chapter), verseNumber: verse.number),
                phraseEdges: ReadPhraseEdges(state.phraseSelection, chapter: chapter, verseNumber: verse.number),
                placements: placements,
                strings: strings,
                onHeadingTap: state.phraseSelection == nil ? nil : sendOutsideTextClick,
                onHeadingHeightChange: headingHeightReporter(of: row.id)
            )
        case let .study(chapter):
            ReadChapterStudyCard(
                chapterLabel: state.settings.isVerticalReadingEnabled
                    ? strings.chapterTitle(bookId: chapter.chapter.bookId, chapterNumber: chapter.chapter.chapterNumber)
                    : nil,
                badge: studyBadge(for: chapter),
                strings: strings,
                onTap: {
                    model.send(
                        ReadUiEventOnChapterStudyClick(
                            bookId: chapter.chapter.bookId,
                            chapterNumber: chapter.chapter.chapterNumber,
                            source: .chapterEnd
                        )
                    )
                }
            )
            .padding(.top, 40)
        case let .end(chapter):
            ReadChapterEndRow(
                chapter: chapter,
                // Vertical reading has the next chapter right below, so only paged reading names the chapters around.
                suggestions: state.settings.isVerticalReadingEnabled ? nil : state.header.navigationSuggestions,
                strings: strings,
                onEvent: model.send
            )
            .onAppear {
                if chapter === chapters.last, state.settings.isVerticalReadingEnabled {
                    model.send(ReadUiEventOnReachedEnd.shared)
                }
            }
        }
    }

    private func sendOutsideTextClick(at point: CGPoint) {
        // The hand that rests on the screen while the Pencil highlights or writes ends no selection.
        guard !placements.pencilStroke.isHandResting else { return }
        #if os(iOS)
        guard TextSelectionEnd.shared.takesTap else { return }
        // A handle at a line's end hangs out of the words, and a finger that lifts before dragging it only let it go.
        let gestures = PhraseGestureContext(
            placements: placements,
            selection: state.phraseSelection,
            onEvent: model.send
        )
        guard gestures.handle(at: point, reach: PhraseHandleReach.dot) == nil else { return }
        #endif
        model.send(ReadPhraseUiEventOnOutsideTextClick.shared)
    }

    /// The badge of the study card of `chapter`. The reader knows it for the chapter in view and its neighbours, so
    /// the cards on screen in vertical reading each keep their own; a chapter with nothing known has none.
    private func studyBadge(for chapter: ReadChapterUiModel) -> StudyBadgeText? {
        let key = ReadChapterKey(chapter)
        let model = state.chapterStudyBadges.first { badge in
            ReadChapterKey(bookId: badge.chapter.bookId, chapterNumber: badge.chapter.chapterNumber) == key
        }
        return model.flatMap { studyStrings.chapterBadge($0.badge) }
    }

    /// Opens on the route's chapter, then brings a verse to focus (a note or study link's target) to the top and
    /// flashes it.
    private func position(for request: ReadFocusRequest) {
        guard request.hasChapters else { return }
        if scroll.topItem == nil {
            // An explicit position keeps the text in place while vertical reading adds the chapter before above it.
            scroll.topItem = .header(
                ReadChapterKey(bookId: state.header.bookId, chapterNumber: state.header.chapterNumber)
            )
        }
        guard let focus = state.verseFocus else { return }
        let chapter = ReadChapterKey(bookId: focus.bookId, chapterNumber: focus.chapterNumber)
        let verseNumbers = focus.verseNumbers.map(\.int32Value)
        if let firstVerse = verseNumbers.min(), rows.contains(where: { $0.id == .verse(chapter, firstVerse) }) {
            scroll.topItem = .verse(chapter, firstVerse)
            let generation = flash.start(chapter: chapter, verseNumbers: Set(verseNumbers))
            Task { @MainActor in
                try? await Task.sleep(for: ReadVerseFlash.holdDuration)
                flash.fadeOut(generation: generation)
            }
        }
        model.send(ReadUiEventOnVerseFocusShown.shared)
    }

    /// Registers the reader font and Lora from the shared resources; the system designs stand in until then, and for
    /// good if a file fails to load.
    private func loadFaces(fontName: String) async {
        let registry = ReaderFontRegistry.shared
        let display = await registry.postScriptName(for: ReaderFaces.displayFontName)
        var text: String?
        if ReaderFontKind(name: fontName) != .system {
            text = await registry.postScriptName(for: fontName)
        }
        faces = ReaderFaces(textPostScriptName: text, displayPostScriptName: display)
    }

    // MARK: Title

    /// The chapter at the top of the text, or the route's before the list reports one.
    private var visibleChapter: ReadChapterKey {
        switch scroll.place {
        case let .header(chapter), let .text(chapter):
            // Until the next scroll the place may be of a chapter no longer here, once vertical reading is off.
            if isStillLoaded(chapter) { return chapter }
        case .loadingPrevious:
            // The loading row above the text belongs to its first chapter.
            if let first = (state.content as? ReadContentUiStateSuccess)?.chapters.first {
                return ReadChapterKey(first)
            }
        case .loadingNext, nil:
            break
        }
        return ReadChapterKey(bookId: state.header.bookId, chapterNumber: state.header.chapterNumber)
    }

    private func isStillLoaded(_ chapter: ReadChapterKey) -> Bool {
        guard let success = state.content as? ReadContentUiStateSuccess else { return true }
        return success.chapters.contains { ReadChapterKey($0) == chapter }
    }

    private var visibleChapterTitle: String {
        strings.chapterTitle(bookId: visibleChapter.bookId, chapterNumber: visibleChapter.chapterNumber)
    }

    /// The chapter's big header names it at the top of the text, so the title appears once that has scrolled away.
    private var isTitleShown: Bool {
        guard let place = scroll.place, place != .loadingPrevious else { return false }
        guard let success = state.content as? ReadContentUiStateSuccess, let first = success.chapters.first else {
            return false
        }
        return place != .header(ReadChapterKey(first))
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .leadingBar) {
            Button {
                model.send(ReadUiEventOnArrowBackClick.shared)
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        // Laid out wide, the bottom bar's read and listen buttons move up here. The read button, the reader's one
        // filled control, stands beside the group of icons, never inside it.
        if isReadButtonInBar {
            ToolbarItem(placement: .trailingBar) {
                ReadStatusButton(
                    isRead: state.header.isChapterRead,
                    placement: .bar(showsName: showsReadStatusName),
                    strings: strings
                ) {
                    model.send(
                        ReadUiEventToggleReadStatus(
                            bookId: state.header.bookId,
                            chapterNumber: state.header.chapterNumber
                        )
                    )
                }
            }
            GlassToolbarSpacer(placement: .trailingBar)
        }
        ToolbarItemGroup(placement: .trailingBar) {
            if model.isWide {
                ReadToolbarListenButton(model: model, chapter: visibleChapter, strings: listeningStrings)
            }
            if !isAppearanceInMenu {
                Button {
                    model.send(ReadUiEventOnAppearanceClick.shared)
                } label: {
                    Label(strings.text("reader_appearance"), systemImage: "textformat.size")
                }
            }
            if !movesBarItemsIntoMenu {
                if !state.isChapterStudyBeside {
                    studyButton
                }
                versionButton
            } else if state.isOpeningChapterStudy {
                // The study picked from the menu has no button in the bar to show it is opening.
                studyProgress
            }
            moreOptionsMenu
            if state.isStudyPaneToggleShown {
                studyPaneToggle
            }
        }
    }

    /// Opens and closes the pane beside the text, in the tint while it is open.
    private var studyPaneToggle: some View {
        let isOpen = state.isChapterStudyBeside
        return Button {
            model.send(ReadUiEventOnStudyPaneToggleClick(isOpen: !isOpen))
        } label: {
            Label(strings.text("side_panel"), systemImage: "sidebar.trailing")
                .foregroundStyle(isOpen ? Color.accentColor : Color.primary)
        }
        .help(strings.text("side_panel"))
        .accessibilityAddTraits(isOpen ? .isSelected : [])
    }

    private var versionButton: some View {
        Button {
            model.send(ReadUiEventManageBibleVersions.shared)
        } label: {
            if let abbreviation = state.header.loadedVersionAbbreviation {
                HStack(spacing: 2) {
                    Text(abbreviation)
                        .font(.subheadline.weight(.semibold))
                    Image(systemName: "chevron.down")
                        .font(.caption2.weight(.bold))
                        .foregroundStyle(.secondary)
                        .accessibilityHidden(true)
                }
            } else {
                ProgressView()
            }
        }
        .accessibilityLabel(strings.text("change_bible_version"))
        .accessibilityValue(state.header.loadedVersionAbbreviation ?? "")
    }

    /// At an accessibility text size an iPhone's bar has no room for the study and the version beside the rest, so
    /// they move into the menu.
    private var movesBarItemsIntoMenu: Bool {
        #if os(iOS)
        dynamicTypeSize.isAccessibilitySize && horizontalSizeClass == .compact
        #else
        false
        #endif
    }

    /// An iPhone held upright keeps the text's appearance in the menu, to leave its bar to the study and the version.
    private var isAppearanceInMenu: Bool {
        #if os(iOS)
        !model.isWide && horizontalSizeClass == .compact && verticalSizeClass == .regular
        #else
        false
        #endif
    }

    /// The reader's overflow menu: the appearance on an iPhone held upright, the annotations, the Bible versions, and
    /// the two reading modes as switches with a check while on. Each entry goes to the ViewModel, which navigates or
    /// flips the setting and tracks it. A SwiftUI menu doesn't say when it opens, so `OnMoreOptionsClick` is never sent
    /// from here.
    private var moreOptionsMenu: some View {
        Menu {
            if isAppearanceInMenu {
                Section {
                    moreOption(.appearance, title: strings.text("reader_appearance"), systemImage: "textformat.size")
                }
            }
            if movesBarItemsIntoMenu, !state.isChapterStudyBeside {
                Section {
                    Button(action: sendChapterStudyClick) {
                        Label(strings.text("chapter_study"), systemImage: "sparkles")
                    }
                    .disabled(state.isOpeningChapterStudy)
                }
            }
            Section {
                moreOption(.annotations, title: strings.text("annotations"), systemImage: "bookmark")
                // With the version out of the bar, this entry is also where the version being read shows.
                moreOption(
                    .bibleVersions,
                    title: movesBarItemsIntoMenu
                        ? strings.versionsMenuTitle(state.header.loadedVersionAbbreviation)
                        : strings.text("manage_bible_versions"),
                    systemImage: "books.vertical"
                )
            }
            Section {
                moreToggle(
                    .verticalReading,
                    title: strings.text("vertical_reading"),
                    systemImage: "arrow.up.and.down",
                    isOn: state.settings.isVerticalReadingEnabled
                )
                moreToggle(
                    .readingRuler,
                    title: strings.text("reading_ruler"),
                    systemImage: "ruler",
                    isOn: state.settings.isRulerEnabled
                )
            }
        } label: {
            Label(strings.text("more_options"), systemImage: BarSymbol.more)
        }
    }

    private func moreOption(_ option: ReaderMoreOption, title: String, systemImage: String) -> some View {
        Button {
            model.send(ReadUiEventOnMoreOptionSelect(option: option))
        } label: {
            Label(title, systemImage: systemImage)
        }
    }

    /// A menu draws a toggle as its icon and title with a check while on; the ViewModel flips the setting, whatever
    /// the binding is handed.
    private func moreToggle(_ option: ReaderMoreOption, title: String, systemImage: String, isOn: Bool) -> some View {
        Toggle(
            isOn: Binding(get: { isOn }, set: { _ in model.send(ReadUiEventOnMoreOptionSelect(option: option)) })
        ) {
            Label(title, systemImage: systemImage)
        }
    }

    private func sendChapterStudyClick() {
        model.send(
            ReadUiEventOnChapterStudyClick(
                bookId: visibleChapter.bookId,
                chapterNumber: visibleChapter.chapterNumber,
                source: .topBar
            )
        )
    }

    /// Stands in the bar for the study while it opens.
    private var studyProgress: some View {
        ProgressView()
            .accessibilityLabel(strings.text("chapter_study"))
    }

    @ViewBuilder
    private var studyButton: some View {
        if state.isOpeningChapterStudy {
            studyProgress
        } else {
            Button(action: sendChapterStudyClick) {
                BarButtonLabel(
                    name: showsStudyName ? strings.text("chapter_study") : nil,
                    systemImage: "sparkles",
                    font: .subheadline.weight(.semibold)
                )
            }
            .accessibilityLabel(studyButtonName)
            #if os(macOS)
            .help(studyButtonName)
            #endif
            // Above the neutral bar buttons, below the read button, the reader's one filled control.
            .tintedGlassButtonStyle()
            .animation(.default, value: showsStudyName)
        }
    }

    /// The study's name and, for who pays with one, how many free studies are left: a tap spends one right away.
    private var studyButtonName: String {
        let name = strings.text("chapter_study")
        guard let free = state.chapterStudyBadge?.badge as? ChapterStudyBadgeModelFree,
              let freeLeft = studyStrings.chapterBadge(free) else { return name }
        return "\(name), \(freeLeft.text)"
    }

    /// The study's name shows while the bar has room: not beside the chapter's title in a compact width, nor at an
    /// accessibility text size, where the name alone would push the other buttons out of the bar.
    private var showsStudyName: Bool {
        #if os(iOS)
        guard !dynamicTypeSize.isAccessibilitySize else { return false }
        return !isTitleShown || horizontalSizeClass == .regular
        #else
        true
        #endif
    }

    /// The read button is named while the bar has room for it beside the chapter's title, by the longest translation. A
    /// Mac's always has: a window too narrow for it isn't laid out wide, so the button is in the bottom bar.
    private var showsReadStatusName: Bool {
        #if os(iOS)
        guard !dynamicTypeSize.isAccessibilitySize else { return false }
        // Beside the study's pane, whose button leaves the bar, the reader's own bar needs less.
        let minWidth: CGFloat = state.isChapterStudyBeside ? 660 : 740
        return readerWidth >= minWidth * max(typeScale / 100, 1)
        #else
        return true
        #endif
    }

    /// An iPhone reading upright gives the loaded text the whole screen while it scrolls down. Laid out wide the bar
    /// carries the read and listen buttons, the Mac's window keeps its toolbar, the ruler's band is placed under the
    /// bar, and a chapter loading or failed has nothing to scroll the bars back with.
    private var hidesBarsOnScroll: Bool {
        #if os(iOS)
        !model.isWide && !state.settings.isRulerEnabled && state.content is ReadContentUiStateSuccess
        #else
        false
        #endif
    }

    /// Paged reading's bar at the bottom. Vertical reading has no single chapter to act on, and each chapter ends
    /// with its own button. Laid out wide, the bar's controls move up to the navigation bar, and the chapter's end
    /// names the chapters around it; a chapter that failed to load has no end, so it keeps the bar to step away.
    private var showsBottomBar: Bool {
        guard !state.settings.isVerticalReadingEnabled else { return false }
        return !model.isWide || state.content is any ReadContentUiStateError
    }

    /// Paged reading with no bottom bar, which happens only laid out wide, has its read button in the navigation bar.
    private var isReadButtonInBar: Bool {
        !state.settings.isVerticalReadingEnabled && !showsBottomBar
    }
}

/// The widest the text gets, so lines stay easy to follow on an iPad or a Mac.
private let readingColumnMaxWidth: CGFloat = 640

/// The column the text is laid out in: in the middle of the reader, or with the margin of notes at its right.
private struct ReadTextColumn: ViewModifier {
    let textWidth: CGFloat
    let horizontalPadding: CGFloat
    let margin: ReadNoteMarginColumns?

    func body(content: Content) -> some View {
        content
            // Beside a margin no narrower either: the margin leaves an update after the reader narrows, and in between
            // the text would wrap into the little left, a passing height the list loses its place by.
            .frame(minWidth: columnsWidth, maxWidth: columnsWidth ?? textWidth)
            .padding(.leading, margin?.leading ?? horizontalPadding)
            .padding(.trailing, margin == nil ? horizontalPadding : 0)
            .frame(maxWidth: .infinity, alignment: margin == nil ? .center : .leading)
    }

    private var columnsWidth: CGFloat? {
        margin.map { $0.textWidth + $0.gap + $0.noteWidth }
    }
}

/// The chapter while it loads: the shape of its header and of a few verses.
private struct ReadSkeleton: View {
    private static let lineWidths: [CGFloat] = [1, 1, 0.92, 1, 0.64, 1, 0.8]

    let label: String
    let maxWidth: CGFloat

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                VStack(spacing: 8) {
                    SkeletonBlock(height: 14)
                        .frame(width: 96)
                    SkeletonBlock(height: 56, cornerRadius: 12)
                        .frame(width: 56)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 24)
                ForEach(Array(Self.lineWidths.enumerated()), id: \.offset) { _, width in
                    SkeletonLine(fraction: width, height: 16)
                }
            }
            .padding(.horizontal, 20)
            .frame(maxWidth: maxWidth)
            .frame(maxWidth: .infinity)
        }
        .scrollDisabled(true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}

/// Keeps the pane beside the reader and the reader's listening ViewModel in step, in two views so that each reads
/// one of the reader's two states: a new word read reaches only the second, which scans nothing.
private struct ReaderSidePanelLink: View {
    let model: ReadScreenModel

    var body: some View {
        ReaderSidePanelAvailability(model: model)
        ReaderSidePanelChoice(model: model)
    }
}

/// Tells the listening ViewModel whether a pane is there to turn, when the reader first shows too, since each new
/// ViewModel starts with none: the study's pane, while the verse selection panel doesn't take its place.
private struct ReaderSidePanelAvailability: View {
    let model: ReadScreenModel
    @Environment(\.isPageCovered) private var isPageCovered

    var body: some View {
        Color.clear
            .onChange(of: ReaderPaneCoordinator.shared.isShown && !hasVerseSelection, initial: true) { _, isAvailable in
                model.sendListening(ReadListeningUiEventOnSidePanelAvailabilityChange(isAvailable: isAvailable))
            }
            // The reader on screen is the one beside the pane, again after a reader pushed over it leaves.
            .onAppear(perform: takePane)
            // Why: on the Mac a covered reader stays in the window, so it doesn't appear again when it is back.
            .onChange(of: isPageCovered) { takePane() }
    }

    private func takePane() {
        guard !isPageCovered else { return }
        ReaderPaneCoordinator.shared.reader = model
    }

    private var hasVerseSelection: Bool {
        guard let success = model.state?.content as? ReadContentUiStateSuccess else { return false }
        return model.state?.phraseSelection != nil
            || success.chapters.contains { chapter in chapter.verses.contains(where: \.isSelected) }
    }
}

/// Mirrors the side the listening ViewModel chose, and whether listening is offered at all, into the pane. A value
/// the ViewModel doesn't know yet leaves the pane as it is.
private struct ReaderSidePanelChoice: View {
    let model: ReadScreenModel

    var body: some View {
        Color.clear
            .onChange(of: ReaderPaneCoordinator.Tab(model.listening?.sidePanel), initial: true) { _, tab in
                if let tab {
                    ReaderPaneCoordinator.shared.tab = tab
                }
            }
            .onChange(of: model.listening?.isAvailable, initial: true) { _, isAvailable in
                if let isAvailable {
                    ReaderPaneCoordinator.shared.isListeningOffered = isAvailable
                }
            }
    }
}

/// What makes the reader position its text again: the chapters arriving, or a new verse to focus.
private struct ReadFocusRequest: Equatable {
    let hasChapters: Bool
    let focusBook: String?
    let focusChapter: Int32?
    let focusVerses: [Int32]

    init(state: ReadUiState, hasChapters: Bool) {
        self.hasChapters = hasChapters
        focusBook = state.verseFocus?.bookId.name
        focusChapter = state.verseFocus?.chapterNumber
        focusVerses = state.verseFocus?.verseNumbers.map(\.int32Value) ?? []
    }
}

/// Flashes the verses a link focused, as the shared reader does: in, hold, then out.
struct ReadVerseFlash {
    /// The fade in and the hold before the fade out.
    static let holdDuration: Duration = .milliseconds(1250)
    private static let maxOpacity = 0.22

    private var chapter: ReadChapterKey?
    private var verseNumbers: Set<Int32> = []
    private var isLit = false
    private var generation = 0

    func opacity(chapter: ReadChapterKey, verseNumber: Int32) -> Double {
        guard isLit, chapter == self.chapter, verseNumbers.contains(verseNumber) else { return 0 }
        return Self.maxOpacity
    }

    /// Lights the verses and returns the flash's generation, which `fadeOut` needs so a newer flash isn't cut short.
    mutating func start(chapter: ReadChapterKey, verseNumbers: Set<Int32>) -> Int {
        self.chapter = chapter
        self.verseNumbers = verseNumbers
        generation += 1
        withAnimation(.easeOut(duration: 0.35)) {
            isLit = true
        }
        return generation
    }

    mutating func fadeOut(generation: Int) {
        guard generation == self.generation else { return }
        withAnimation(.easeInOut(duration: 1.1)) {
            isLit = false
        }
    }
}
