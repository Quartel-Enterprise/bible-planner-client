import type { BookCover } from '@/components/cover/model'

/*
 * The shapes of the shared library's book finale types that the sheet reads (JsBookFinaleState and the rest of
 * BookFinalePresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface BookFinaleState {
  /** The BookId name ("RUT"), which loadBookNames() names. */
  readonly bookId: string
  readonly cover: BookCover
  /** Where the color rises from, from 0 to 1: the last chapter is already read here. */
  readonly initialReadShare: number
  /** Whether to play the finale, until handleFinaleEnd(). */
  readonly isFinalePlaying: boolean
  /** The person's switch; the system's own request for less motion is for the screen to add. */
  readonly areCoverAnimationsEnabled: boolean
  /** The passages of the line under the cover ("3:15–17"), the finale's only once it was seen. Empty hides the line. */
  readonly coverPassages: readonly string[]
}

/** The events the sheet sends: BookFinalePresenter's handle methods, or a test's fake. */
export interface BookFinaleEvents {
  /** The finale's drawing ended, or had nothing to move: it counts as seen. */
  handleFinaleEnd(): void
  /** The cover couldn't be drawn: its finale stays unseen for the next visit. */
  handleCoverFail(): void
  /** Plays the finale again, and does nothing before it was seen. */
  handleCoverClick(): void
  handleContinue(): void
  /** Every other way to close it. */
  handleDismiss(): void
}
