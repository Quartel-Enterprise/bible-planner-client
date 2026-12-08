/*
 * The shapes of the shared library's books types that the screen reads (JsBooksState and the rest of
 * BooksPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface Book {
  readonly id: string
  readonly name: string
  readonly chapterProgressText: string
  readonly progress: number
  readonly percentageText: string
  readonly isCompleted: boolean
  readonly isFavorite: boolean
}

export interface BookGroup {
  readonly key: string
  readonly testament: string
  readonly books: readonly Book[]
}

export interface BookFilter {
  readonly type: string
  readonly isSelected: boolean
}

export interface BookSuggestion {
  readonly id: string
  readonly name: string
}

/** Set when nothing matched the search as typed: the books shown are those of shownName instead. */
export interface BookSearchCorrection {
  readonly shownName: string
  readonly typedQuery: string
  readonly suggestions: readonly BookSuggestion[]
}

/**
 * A passage the search text names as a reference ("gn 1:13"). verseTextState is "chapter" for a whole chapter,
 * "loading", "unavailable" when no Bible version is downloaded, "hidden" when there is no text to show though a version
 * is downloaded, or "loaded" with verseText.
 */
export interface BookPassage {
  readonly bookId: string
  readonly title: string
  readonly chapterNumber: number
  readonly chapterCount: number
  readonly isChapterRead: boolean
  readonly verseTextState: string
  readonly verseText: string | null | undefined
}

/**
 * A reference to a chapter ("chapter": chapterNumber is past count) or verse ("verse": verseNumber is past count)
 * that doesn't exist.
 */
export interface BookReferenceNotice {
  readonly kind: string
  readonly bookName: string
  readonly chapterNumber: number
  readonly verseNumber: number | null | undefined
  readonly count: number
}

export interface Microphone {
  readonly id: string
  readonly name: string
}

export interface MicrophonePicker {
  readonly microphones: readonly Microphone[]
  readonly selectedId: string
}

export interface BooksState {
  readonly testament: string
  readonly searchQuery: string
  /** The text the book names mark: the corrected name when the search was corrected. */
  readonly highlightQuery: string
  readonly searchCorrection: BookSearchCorrection | null | undefined
  readonly passages: readonly BookPassage[]
  readonly referenceNotice: BookReferenceNotice | null | undefined
  /** The voice search sheet: "hidden", "listening", "not_understood" or "microphone_denied". */
  readonly voiceSearch: string
  /** What the recognizer has understood so far, while listening. */
  readonly voiceTranscript: string
  /** The inputs voice search can listen on; set only when there is more than one to choose from. */
  readonly microphonePicker: MicrophonePicker | null | undefined
  readonly showsTestamentToggle: boolean
  readonly groups: readonly BookGroup[]
  readonly filteredBooks: readonly Book[]
  readonly filters: readonly BookFilter[]
  readonly sortOrder: string | null | undefined
  readonly layout: string
}

/** The events the screen sends: BooksPresenter's handle methods, or a test's fake. */
export interface BooksEvents {
  handleSearchQueryChange(query: string): void
  handleClearSearch(): void
  /** False when the suggestion is no longer current and was ignored. */
  handleSearchSuggestionClick(bookId: string): boolean
  /** False when the passage is no longer current and was ignored. */
  handlePassageClick(title: string): boolean
  /** Enter in the search field: opens the first passage when the text is a reference. */
  handleSearchSubmit(): void
  handleVoiceSearchClick(): void
  handleVoiceSearchRetry(): void
  handleVoiceSearchCancel(): void
  handleMicrophoneDeniedDismiss(): void
  handleMicrophoneSelect(microphoneId: string): void
  handleMicrophoneMenuOpenChange(isOpen: boolean): void
  handleTestamentSelect(testament: string): void
  handleFilterToggle(filter: string): void
  handleFilterMenuOpenChange(isOpen: boolean): void
  handleSortOrderSelect(sortOrder: string): void
  handleSortMenuOpenChange(isOpen: boolean): void
  handleLayoutSelect(layout: string): void
  handleFavoriteToggle(bookId: string): void
  handleBookClick(bookId: string): void
}
