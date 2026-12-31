import { clamp } from '@/lib/clamp'
import type { CoverSegment } from './model'

/** Where a segment starts and ends, in frames of the file. */
export interface FrameRange {
  readonly start: number
  readonly end: number
}

/** A series' cover has the loop alone. */
export type SegmentRanges = Readonly<{ loop: FrameRange } & Partial<Record<CoverSegment, FrameRange>>>

/** What the cover should come to show: the share of the book read, from 0 to 1, and the segment to play. */
export interface CoverGoal {
  readonly share: number
  readonly segment: CoverSegment
}

/** What the cover shows now. */
export interface CoverMoment extends CoverGoal {
  readonly frame: number
}

const FRAMES_PER_MS = 30 / 1000
/** The time the color takes to rise over a whole cover. */
const FULL_RISE_MS = 2000
/** The most the loop may take to reach its end once the finale waits for it. */
const LONGEST_WAIT_FRAMES = 2000 * FRAMES_PER_MS

/** The picture of a cover that doesn't move: the first frame, or the one after the finale once its moment has come. */
export function stillMoment(goal: CoverGoal, ranges: SegmentRanges): CoverMoment {
  return momentAt(goal.segment === 'loop' ? 'loop' : 'finished', goal.share, ranges)
}

/** What the cover shows as its goal changes: the finale from its start, when it is asked for again. */
export function retarget(moment: CoverMoment, previous: CoverGoal, goal: CoverGoal, ranges: SegmentRanges): CoverMoment {
  const isAsked = goal.segment === 'finale' && previous.segment !== 'finale'
  return isAsked && moment.segment === 'finished' ? momentAt('finale', moment.share, ranges) : moment
}

/** Whether time changes nothing: a book not started is grey and still. */
export function isAtRest(moment: CoverMoment, goal: CoverGoal): boolean {
  return moment.share <= 0 && goal.share <= 0
}

/** The cover after some time, on its way to the goal. */
export function advance(moment: CoverMoment, goal: CoverGoal, ranges: SegmentRanges, elapsedMs: number): CoverMoment {
  const step = elapsedMs / FULL_RISE_MS
  const share = clamp(goal.share, moment.share - step, moment.share + step)
  const { segment, frame } = redirect(moment, goal, ranges)
  const range = ranges[segment] ?? ranges.loop
  const isFinaleDue = segment === 'loop' && goal.segment === 'finale' && share >= 1 && ranges.finale !== undefined
  // Why: the speed is a share of the whole loop's, not of what is left of it, so it stays the same until the end.
  const speed = isFinaleDue ? Math.max(1, (range.end - range.start) / LONGEST_WAIT_FRAMES) : 1
  const next = frame + elapsedMs * FRAMES_PER_MS * speed
  if (next < range.end) return { segment, share, frame: next }
  if (isFinaleDue) return momentAt('finale', share, ranges)
  if (segment === 'finale') return momentAt('finished', share, ranges)
  return { segment, share, frame: range.start + ((next - range.start) % (range.end - range.start)) }
}

/*
 * Why: a finale that is playing goes on when the goal becomes "finished", which is what marking it as seen while it
 * plays does. A book that stops being finished starts over.
 */
function redirect(moment: CoverMoment, goal: CoverGoal, ranges: SegmentRanges): CoverMoment {
  if (goal.segment === 'loop' && moment.segment !== 'loop') return momentAt('loop', moment.share, ranges)
  if (goal.segment === 'finished' && moment.segment === 'loop') return momentAt('finished', moment.share, ranges)
  return moment
}

function momentAt(segment: CoverSegment, share: number, ranges: SegmentRanges): CoverMoment {
  const range = ranges[segment]
  return range ? { segment, share, frame: range.start } : { segment: 'loop', share, frame: ranges.loop.start }
}
