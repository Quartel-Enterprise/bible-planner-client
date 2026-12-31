import { clamp } from '@/lib/clamp'

/*
 * The measures of the cover at the top of a book's page, from docs/cover-format.md of bible-planner-media ("The top of
 * the book's page").
 */

/** The page's width from which its cover is a card beside the name; the @min-[600px] classes say the same. */
export const CARD_MIN_WIDTH = 600
export const FOLD_MS = 240

const FOLD_SHARE = 0.74
const UNFOLD_SHARE = 0.66

/** A place inside the cover's own at rest, in pixels. */
export interface Box {
  readonly left: number
  readonly top: number
  readonly width: number
  readonly height: number
}

/**
 * Whether the cover is folded into the thumbnail, by the share of it that scrolled under the bar. It folds later than
 * it unfolds, so a finger resting at the edge doesn't flip it back and forth.
 */
export function isFoldedAt(share: number, wasFolded: boolean): boolean {
  return share > (wasFolded ? UNFOLD_SHARE : FOLD_SHARE)
}

/**
 * What is left to see of a cover cut from above by what scrolled away. Scrolled far, the page leaves it no room at
 * all, and the thumbnail's height is then the least it opens to.
 */
export function cutFromAbove(rest: { width: number; height: number }, cut: number, leastHeight: number): Box {
  const top = clamp(cut, 0, Math.max(0, rest.height - leastHeight))
  return { left: 0, top, width: rest.width, height: rest.height - top }
}

export function mix(from: number, to: number, share: number): number {
  return from + (to - from) * share
}

export function mixBoxes(from: Box, to: Box, share: number): Box {
  return {
    left: mix(from.left, to.left, share),
    top: mix(from.top, to.top, share),
    width: mix(from.width, to.width, share),
    height: mix(from.height, to.height, share),
  }
}

/** Starts and ends slowly, from 0 to 1. */
export function ease(share: number): number {
  return share * share * (3 - 2 * share)
}
