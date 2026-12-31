/* What the shared library says of a cover (JsBookCover), which the list of books and the book's page both draw. */

/** A book's cover. The finale stays out of it until it was seen. */
export interface BookCover {
  /** How much of it is colored, from the bottom: 0 to 1. */
  readonly readShare: number
  readonly isCheckVisible: boolean
  readonly isFinaleVisible: boolean
}
