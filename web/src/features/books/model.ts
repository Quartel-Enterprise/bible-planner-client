/*
 * The shapes of the shared library's books types that the screen reads (JsBooksState and the rest of
 * BooksPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

import type {
  ReferenceNotice,
  SearchCorrection,
  SearchSuggestion,
  VoiceSearchEvents,
  VoiceSearchState,
} from '@/components/search/model'

export type BookSuggestion = SearchSuggestion
export type BookReferenceNotice = ReferenceNotice

/** A book's cover. The finale stays out of it until it was seen. */
export interface BookCover {
  /** How much of it is colored, from the bottom: 0 to 1. */
  readonly readShare: number
  readonly isCheckVisible: boolean
  readonly isFinaleVisible: boolean
}

export interface Book {
  readonly id: string
  readonly name: string
  readonly chapterProgressText: string
  readonly progress: number
  readonly percentageText: string
  readonly isCompleted: boolean
  readonly isFavorite: boolean
  /** null while the covers are off, and the book keeps its icon. */
  readonly cover: BookCover | null | undefined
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

export interface BooksState extends VoiceSearchState {
  readonly testament: string
  readonly searchQuery: string
  /** The text the book names mark: the corrected name when the search was corrected. */
  readonly highlightQuery: string
  readonly searchCorrection: SearchCorrection | null | undefined
  readonly passages: readonly BookPassage[]
  readonly referenceNotice: BookReferenceNotice | null | undefined
  readonly showsTestamentToggle: boolean
  readonly groups: readonly BookGroup[]
  readonly filteredBooks: readonly Book[]
  readonly filters: readonly BookFilter[]
  readonly sortOrder: string | null | undefined
  readonly layout: string
  /** The person's switch; the system's reduced motion is for the page to add. */
  readonly areCoverAnimationsEnabled: boolean
}

/** The events the screen sends: BooksPresenter's handle methods, or a test's fake. */
export interface BooksEvents extends VoiceSearchEvents {
  handleSearchQueryChange(query: string): void
  handleClearSearch(): void
  /** False when the suggestion is no longer current and was ignored. */
  handleSearchSuggestionClick(bookId: string): boolean
  /** False when the passage is no longer current and was ignored. */
  handlePassageClick(title: string): boolean
  /** Enter in the search field: opens the first passage when the text is a reference. */
  handleSearchSubmit(): void
  handleTestamentSelect(testament: string): void
  handleFilterToggle(filter: string): void
  handleFilterMenuOpenChange(isOpen: boolean): void
  handleSortOrderSelect(sortOrder: string): void
  handleSortMenuOpenChange(isOpen: boolean): void
  handleLayoutSelect(layout: string): void
  handleFavoriteToggle(bookId: string): void
  handleBookClick(bookId: string): void
}
