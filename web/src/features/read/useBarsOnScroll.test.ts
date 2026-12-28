import { act, renderHook } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { barsShown, scrollBars, useBarsOnScroll, type BarsOnScroll } from './useBarsOnScroll'

function scrollThrough(offsets: number[], start: BarsOnScroll = barsShown, textEndBelow = Number.POSITIVE_INFINITY): BarsOnScroll {
  let bars = start
  offsets.slice(1).forEach((offset, index) => {
    bars = scrollBars(bars, offsets[index] ?? offset, offset, textEndBelow)
  })
  return bars
}

describe('scrollBars', () => {
  it('hides the bars once the page scrolled down past the threshold', () => {
    expect(scrollThrough([100, 110, 130])).toMatchObject({ isHeaderHidden: true, isBottomBarHidden: true })
  })

  it('keeps the bars for a scroll down shorter than the threshold', () => {
    expect(scrollThrough([100, 110, 120])).toMatchObject({ isHeaderHidden: false, isBottomBarHidden: false })
  })

  it('shows the bars again once the page scrolled up past the threshold', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollThrough([200, 190, 170], hidden)).toMatchObject({ isHeaderHidden: false, isBottomBarHidden: false })
  })

  it('keeps the bars hidden for a wobble up shorter than the threshold', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollThrough([200, 190], hidden)).toMatchObject({ isHeaderHidden: true, isBottomBarHidden: true })
  })

  it('counts again from a turn of direction', () => {
    // Why: 20 down, then 10 up, then 20 down: no single run reaches the threshold.
    expect(scrollThrough([100, 120, 110, 130])).toMatchObject({ isHeaderHidden: false, isBottomBarHidden: false })
  })

  it('shows the bars near the top of the page', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollBars(hidden, 200, 4, Number.POSITIVE_INFINITY)).toEqual(barsShown)
  })

  it('shows only the bottom bar once the text ends', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollThrough([200, 210], hidden, 0)).toMatchObject({ isHeaderHidden: true, isBottomBarHidden: false })
  })

  it('keeps the bottom bar while the page goes on down past the end of the text', () => {
    expect(scrollThrough([200, 300, 400], barsShown, 0).isBottomBarHidden).toBe(false)
  })

  it('keeps the bottom bar as the page leaves the end of the text upwards', () => {
    const atEnd = scrollThrough([100, 200], barsShown, 0)
    expect(scrollThrough([200, 190], atEnd).isBottomBarHidden).toBe(false)
  })

  it('keeps the bottom bar while the page rocks at the end of the text', () => {
    const atEnd = scrollThrough([100, 200], barsShown, 0)
    const above = scrollThrough([200, 160], atEnd, 40)
    expect(scrollThrough([160, 200], above, 40).isBottomBarHidden).toBe(false)
  })

  it('keeps the bottom bar hidden until the text ends', () => {
    const hidden = scrollThrough([100, 200])
    expect(scrollThrough([200, 240], hidden, 40).isBottomBarHidden).toBe(true)
  })

  it('hides the bottom bar again once the page scrolls down away from the end', () => {
    const left = scrollThrough([400, 200], barsShown)
    expect(scrollThrough([200, 240], left).isBottomBarHidden).toBe(true)
  })
})

describe('useBarsOnScroll', () => {
  const lastVerseId = 'last-verse'
  let lastVerseBottom = 0

  afterEach(() => {
    vi.restoreAllMocks()
    document.body.innerHTML = ''
    window.scrollY = 0
  })

  function renderBars(textEndId: string | null, isEnabled = true) {
    const lastVerse = document.createElement('p')
    lastVerse.id = lastVerseId
    vi.spyOn(lastVerse, 'getBoundingClientRect').mockImplementation(() => new DOMRect(0, 0, 0, lastVerseBottom))
    document.body.append(lastVerse)
    return renderHook(() => useBarsOnScroll(isEnabled, textEndId)).result
  }

  /** Scrolls the page, which leaves the last verse's end that far below the window's bottom. */
  function scrollTo(offset: number, endBelowWindow: number, isByHand = true) {
    lastVerseBottom = window.innerHeight + endBelowWindow
    window.scrollY = offset
    act(() => {
      if (isByHand) window.dispatchEvent(new Event('wheel'))
      window.dispatchEvent(new Event('scroll'))
    })
  }

  it('brings the bottom bar back as the last verse ends on the screen', () => {
    const bars = renderBars(lastVerseId)
    scrollTo(500, 100)
    expect(bars.current.isBottomBarHidden).toBe(true)

    scrollTo(600, 0)

    expect(bars.current).toMatchObject({ isHeaderHidden: true, isBottomBarHidden: false })
  })

  it('brings it back when the page got there by itself, as following the narration', () => {
    vi.spyOn(performance, 'now').mockReturnValue(0)
    const bars = renderBars(lastVerseId)
    scrollTo(500, 100)
    vi.spyOn(performance, 'now').mockReturnValue(60_000)

    scrollTo(600, 0, false)

    expect(bars.current.isBottomBarHidden).toBe(false)
  })

  it('leaves the bars away at the end of a text with no end to act on', () => {
    const bars = renderBars(null)

    scrollTo(500, 0)

    expect(bars.current.isBottomBarHidden).toBe(true)
  })

  it('keeps the bars shown while disabled', () => {
    const bars = renderBars(lastVerseId, false)

    scrollTo(500, 100)

    expect(bars.current).toEqual(barsShown)
  })
})
