import { describe, expect, it } from 'vitest'

import { barsShown, scrollBars, type BarsOnScroll } from './useBarsOnScroll'

function scrollThrough(offsets: number[], start: BarsOnScroll = barsShown): BarsOnScroll {
  let bars = start
  offsets.slice(1).forEach((offset, index) => {
    bars = scrollBars(bars, offsets[index] ?? offset, offset)
  })
  return bars
}

describe('scrollBars', () => {
  it('hides the bars once the page scrolled down past the threshold', () => {
    expect(scrollThrough([100, 110, 130]).isHidden).toBe(true)
  })

  it('keeps the bars for a scroll down shorter than the threshold', () => {
    expect(scrollThrough([100, 110, 120]).isHidden).toBe(false)
  })

  it('shows the bars again once the page scrolled up past the threshold', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollThrough([200, 190, 170], hidden).isHidden).toBe(false)
  })

  it('keeps the bars hidden for a wobble up shorter than the threshold', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollThrough([200, 190], hidden).isHidden).toBe(true)
  })

  it('counts again from a turn of direction', () => {
    // Why: 20 down, then 10 up, then 20 down: no single run reaches the threshold.
    expect(scrollThrough([100, 120, 110, 130]).isHidden).toBe(false)
  })

  it('shows the bars near the top of the page', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollBars(hidden, 200, 4)).toEqual(barsShown)
  })
})
