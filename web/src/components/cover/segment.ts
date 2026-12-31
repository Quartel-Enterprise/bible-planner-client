import type { BookCover, CoverSegment } from './model'

/** The one rule of every place that draws a book's cover, so none of them gives away a finale nobody saw yet. */
export function segmentOf(cover: BookCover, isFinalePlaying: boolean): CoverSegment {
  if (isFinalePlaying) return 'finale'
  return cover.isFinaleVisible ? 'finished' : 'loop'
}
