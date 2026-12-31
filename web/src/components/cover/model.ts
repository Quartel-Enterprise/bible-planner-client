/** The files of a cover, as JsCover has them: Lottie as text, both null while there is no cover to draw. */
export interface Cover {
  readonly coloredJson: string | null | undefined
  /** null for a series' cover, which is always in full color. */
  readonly greyJson: string | null | undefined
}

/** CoverKind's names: the upright cover of a book, its wide one, and the cover of its series of episodes. */
export type CoverKind = 'BOOK' | 'BOOK_HEADER' | 'SERIES'

/**
 * What a cover plays. "loop" repeats until the book is finished and its finale seen, and "finished" from then on.
 * "finale" plays the finale once: the color reaches the top, the loop runs to its end, the finale plays, and
 * "finished" repeats after it.
 */
export type CoverSegment = 'loop' | 'finale' | 'finished'
