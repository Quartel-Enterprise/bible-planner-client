import { useEffect, useState } from 'react'

/*
 * On a phone the reader's header and bottom bar slide away as the reader scrolls down into the text and come back as
 * it scrolls up, as the Android app's reader does, so the text gets the whole screen.
 */

/** How far the page scrolls one way before the bars follow, so a finger's wobble doesn't flick them. */
const travelThreshold = 24
/** Near the top of the page the bars always show: the chapter's header sits under them. */
const topSlack = 8
/** How long after the reader's last touch, wheel or key a scroll still counts as theirs (a fling keeps going). */
const userScrollWindowMs = 1500

export interface BarsOnScroll {
  isHidden: boolean
  /** How far the page went the latest way it scrolled, down positive. */
  travel: number
}

export const barsShown: BarsOnScroll = { isHidden: false, travel: 0 }

/** The bars after the page scrolled from oldOffset to newOffset, both from the top of the page. */
export function scrollBars(bars: BarsOnScroll, oldOffset: number, newOffset: number): BarsOnScroll {
  if (newOffset <= topSlack) return barsShown
  const delta = newOffset - oldOffset
  if (delta === 0) return bars
  // Why: a turn of direction starts counting again, so the bars answer the latest way the reader went.
  const travel = (delta > 0) === (bars.travel > 0) ? bars.travel + delta : delta
  if (travel > travelThreshold) return { isHidden: true, travel }
  if (travel < -travelThreshold) return { isHidden: false, travel }
  return { isHidden: bars.isHidden, travel }
}

/**
 * Whether the reader's bars are slid away, following the window's scroll while enabled. Reaching the top shows them
 * however the page got there; otherwise only the reader's own scroll moves them: listening following its verse or a
 * chapter added above the text scrolls the page with no touch, wheel or key before it.
 */
export function useBarsHiddenOnScroll(isEnabled: boolean): boolean {
  const [bars, setBars] = useState(barsShown)
  useEffect(() => {
    if (!isEnabled) return
    let lastOffset = window.scrollY
    let lastHeight = document.documentElement.scrollHeight
    let lastUserInputAt = Number.NEGATIVE_INFINITY
    const onUserInput = () => {
      lastUserInputAt = performance.now()
    }
    const onScroll = () => {
      const offset = window.scrollY
      const height = document.documentElement.scrollHeight
      const oldOffset = lastOffset
      // Why: the bottom bar folding away shortens the page, and the browser pulling the scroll up with it is no
      // scroll of the reader's.
      const isResize = height !== lastHeight
      lastOffset = offset
      lastHeight = height
      if (offset <= topSlack) {
        setBars(barsShown)
        return
      }
      if (isResize || performance.now() - lastUserInputAt > userScrollWindowMs) return
      setBars((current) => scrollBars(current, oldOffset, offset))
    }
    const inputEvents = ['touchstart', 'touchmove', 'wheel', 'keydown'] as const
    for (const name of inputEvents) window.addEventListener(name, onUserInput, { passive: true })
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      for (const name of inputEvents) window.removeEventListener(name, onUserInput)
      window.removeEventListener('scroll', onScroll)
      // Why: enabled again (back on top, narrow again), the bars start out shown.
      setBars(barsShown)
    }
  }, [isEnabled])
  return isEnabled && bars.isHidden
}
