import { describe, expect, it } from 'vitest'

import { cutFromAbove, isFoldedAt, mixBoxes } from './coverFold'

describe('isFoldedAt', () => {
  it.each([
    [0, false, false],
    [0.74, false, false],
    [0.75, false, true],
    [0.67, true, true],
    [0.66, true, false],
    [-0.1, true, false],
  ])('at %f of the way, folded before: %s, is folded: %s', (share, wasFolded, expected) => {
    expect(isFoldedAt(share, wasFolded)).toBe(expected)
  })
})

describe('cutFromAbove', () => {
  const rest = { width: 400, height: 300 }

  it('keeps the bottom of the cover', () => {
    expect(cutFromAbove(rest, 200, 36)).toEqual({ left: 0, top: 200, width: 400, height: 100 })
  })

  it('leaves a cover that was not reached whole', () => {
    expect(cutFromAbove(rest, -56, 36)).toEqual({ left: 0, top: 0, width: 400, height: 300 })
  })

  it('leaves the height of the thumbnail once the page scrolled past it', () => {
    expect(cutFromAbove(rest, 900, 36)).toEqual({ left: 0, top: 264, width: 400, height: 36 })
  })
})

describe('mixBoxes', () => {
  it('goes from one place to the other', () => {
    const from = { left: 0, top: 200, width: 400, height: 100 }
    const to = { left: 56, top: 210, width: 64, height: 36 }

    expect(mixBoxes(from, to, 0)).toEqual(from)
    expect(mixBoxes(from, to, 0.5)).toEqual({ left: 28, top: 205, width: 232, height: 68 })
    expect(mixBoxes(from, to, 1)).toEqual(to)
  })
})
