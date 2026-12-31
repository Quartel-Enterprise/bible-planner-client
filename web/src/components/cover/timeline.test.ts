import { describe, expect, it } from 'vitest'

import type { CoverSegment } from './model'
import { advance, isAtRest, retarget, stillMoment, type CoverGoal, type CoverMoment, type SegmentRanges } from './timeline'

const ranges: SegmentRanges = {
  loop: { start: 0, end: 240 },
  finale: { start: 240, end: 360 },
  finished: { start: 360, end: 600 },
}

const goal = (share: number, segment: CoverSegment = 'loop'): CoverGoal => ({ share, segment })
const moment = (segment: CoverSegment, frame: number, share = 1): CoverMoment => ({ segment, frame, share })

/** The cover after some time, moved picture by picture as the page does. */
function play(from: CoverMoment, to: CoverGoal, ms: number, stepMs = 10): CoverMoment {
  let current = from
  for (let elapsed = 0; elapsed < ms; elapsed += stepMs) current = advance(current, to, ranges, stepMs)
  return current
}

describe('advance', () => {
  it('plays 30 frames a second', () => {
    expect(advance(moment('loop', 0), goal(1), ranges, 100).frame).toBeCloseTo(3)
  })

  it('repeats the loop and the finished segment without leaving them', () => {
    expect(advance(moment('loop', 239), goal(1), ranges, 100)).toEqual(moment('loop', 2))
    expect(advance(moment('finished', 599), goal(1, 'finished'), ranges, 100)).toEqual(moment('finished', 362))
  })

  it('raises the color over a whole cover in two seconds, and over a quarter in half a second', () => {
    expect(play(moment('loop', 0, 0), goal(1), 1000).share).toBeCloseTo(0.5)
    expect(play(moment('loop', 0, 0), goal(1), 2000).share).toBeCloseTo(1)
    expect(play(moment('loop', 0, 0.25), goal(0.5), 500).share).toBeCloseTo(0.5)
  })

  it('stops the color at the share read, on the way up and down', () => {
    expect(play(moment('loop', 0, 0.2), goal(0.5), 5000).share).toBe(0.5)
    expect(play(moment('loop', 0, 0.8), goal(0.5), 5000).share).toBe(0.5)
  })

  it('never plays the finale of a full cover whose finale was not asked for', () => {
    expect(play(moment('loop', 0), goal(1), 30_000).segment).toBe('loop')
  })

  it('waits for the color to reach the top before the finale', () => {
    expect(play(moment('loop', 235, 0.5), goal(1, 'finale'), 900).segment).toBe('loop')
  })

  it('brings the finale within two seconds of the full color, wherever the loop is', () => {
    expect(play(moment('loop', 0), goal(1, 'finale'), 1900).segment).toBe('loop')
    expect(play(moment('loop', 0), goal(1, 'finale'), 2100).segment).toBe('finale')
  })

  it('plays the finale once at normal speed, and repeats finished after it', () => {
    const start = moment('finale', 240)
    expect(play(start, goal(1, 'finale'), 3900).segment).toBe('finale')
    expect(play(start, goal(1, 'finale'), 4100).segment).toBe('finished')
    expect(play(start, goal(1, 'finale'), 30_000).segment).toBe('finished')
  })

  it('goes from the loop to finished when the finale was seen elsewhere', () => {
    expect(advance(moment('loop', 100), goal(1, 'finished'), ranges, 0)).toEqual(moment('finished', 360))
  })

  it('lets a finale that is marked as seen while it plays go on', () => {
    expect(advance(moment('finale', 300), goal(1, 'finished'), ranges, 100).segment).toBe('finale')
  })

  it('starts over when the book stops being finished', () => {
    expect(advance(moment('finished', 500), goal(0.9), ranges, 0)).toMatchObject({ segment: 'loop', frame: 0 })
  })

  it('repeats the loop of a cover that has nothing else', () => {
    const series: SegmentRanges = { loop: ranges.loop }

    expect(advance(moment('loop', 239), goal(1, 'finale'), series, 100).segment).toBe('loop')
    expect(advance(moment('loop', 0), goal(1, 'finished'), series, 100).segment).toBe('loop')
  })
})

describe('retarget', () => {
  it('plays the finale again when it is asked for again', () => {
    expect(retarget(moment('finished', 400), goal(1, 'finished'), goal(1, 'finale'), ranges)).toEqual(moment('finale', 240))
  })

  it('keeps a finale that ended from starting again by itself', () => {
    expect(retarget(moment('finished', 400), goal(1, 'finale'), goal(1, 'finale'), ranges)).toEqual(moment('finished', 400))
  })
})

describe('stillMoment', () => {
  it('shows the first frame until the moment of the finale, and the one after it from then on', () => {
    expect(stillMoment(goal(0.5), ranges)).toEqual(moment('loop', 0, 0.5))
    expect(stillMoment(goal(1), ranges)).toEqual(moment('loop', 0))
    expect(stillMoment(goal(1, 'finale'), ranges)).toEqual(moment('finished', 360))
    expect(stillMoment(goal(1, 'finished'), ranges)).toEqual(moment('finished', 360))
  })
})

describe('isAtRest', () => {
  it('holds a book not started still, and only that one', () => {
    expect(isAtRest(moment('loop', 0, 0), goal(0))).toBe(true)
    expect(isAtRest(moment('loop', 0, 0), goal(0.1))).toBe(false)
    expect(isAtRest(moment('loop', 0, 0.1), goal(0))).toBe(false)
  })
})
