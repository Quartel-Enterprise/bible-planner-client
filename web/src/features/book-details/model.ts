/*
 * The shapes of the shared library's book details types that the screen reads (JsBookDetailsState and the rest of
 * BookDetailsPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

import type { BookCover } from '@/components/cover/model'

/** The id of the open book's title, which names the panel the main screen draws it in. One book shows at a time. */
export const BOOK_TITLE_ID = 'open-book-title'

export interface BookChapter {
  readonly number: number
  readonly isRead: boolean
}

export interface BookDetailsState {
  /** The BookId name ("GEN"), which loadBookNames() names. */
  readonly bookId: string
  /** The BookGroup key ("pentateuch"), which loadBookTitles() names. */
  readonly groupKey: string
  readonly chapters: readonly BookChapter[]
  /** The read share, from 0 to 1. */
  readonly progress: number
  /** The whole read percentage, from 0 to 100, as the ViewModel rounds it for every UI. */
  readonly readPercentage: number
  readonly readChaptersCount: number
  readonly totalChaptersCount: number
  readonly areAllChaptersRead: boolean
  readonly isFavorite: boolean
  readonly isSynopsisExpanded: boolean
  /** Whether the ViewModel is asking before it unmarks every chapter of a finished book. */
  readonly isConfirmingUnmarkAll: boolean
  /** null until the finales seen are read, and the page looks meanwhile as it does without a cover. */
  readonly cover: BookCover | null | undefined
  /** The person's switch; the system's own request for less motion is for the screen to add. */
  readonly areCoverAnimationsEnabled: boolean
  /** The passages of the line under the cover ("3:15–17"), the finale's only once it was seen. Empty hides the line. */
  readonly coverPassages: readonly string[]
  /** Whether the page goes back to its top and plays the finale in the cover, until handleFinaleEnd(). */
  readonly isFinalePlaying: boolean
}

/** The events the screen sends: BookDetailsPresenter's handle methods, or a test's fake. */
export interface BookDetailsEvents {
  handleBack(): void
  handleToggleFavorite(): void
  handleToggleSynopsis(): void
  /** Marks every chapter as read, or, on a finished book, has the ViewModel ask before it unmarks them. */
  handleToggleAllChapters(): void
  handleUnmarkAllConfirm(): void
  handleUnmarkAllDismiss(): void
  handleChapterClick(chapterNumber: number): void
  /** Opens the reader at one of coverPassages, with its verses highlighted. */
  handleCoverPassageClick(reference: string): void
  /** The finale's drawing ended, or had nothing to move: it counts as seen. */
  handleFinaleEnd(): void
  /** The cover couldn't be drawn: its finale stays unseen for the next visit. */
  handleCoverFail(): void
  /** Plays the finale again, and does nothing before it was seen. */
  handleCoverClick(): void
}
