/** The files of a cover, as JsCover has them: Lottie as text, both null while there is no cover to draw. */
export interface Cover {
  readonly coloredJson: string | null | undefined
  /** null for a series' cover, which is always in full color. */
  readonly greyJson: string | null | undefined
}

/** A cover there is something to draw of. */
export type DrawableCover = Cover & { readonly coloredJson: string }

/** CoverKind's names: the upright cover of a book, its wide one, and the cover of its series of episodes. */
export type CoverKind = 'BOOK' | 'BOOK_HEADER' | 'SERIES'

/**
 * What a cover plays. "loop" repeats until the book is finished and its finale seen, and "finished" from then on.
 * "finale" plays the finale once: the color reaches the top, the loop runs to its end, the finale plays, and
 * "finished" repeats after it.
 */
export type CoverSegment = 'loop' | 'finale' | 'finished'

/** A book's cover. The finale stays out of it until it was seen. */
export interface BookCover {
  /** How much of it is colored, from the bottom: 0 to 1. */
  readonly readShare: number
  readonly isCheckVisible: boolean
  readonly isFinaleVisible: boolean
}
