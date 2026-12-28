import { useEffect, useState } from 'react'

/*
 * On a phone the reader's header and bottom bar slide away as the reader scrolls down into the text and come back as
 * it scrolls up, as the Android app's reader does, so the text gets the whole screen. The bottom bar also comes back as
 * the text ends, where the reader looks for "Mark as Read", and the header stays away.
 */

/** How far the page scrolls one way before the bars follow, so a finger's wobble doesn't flick them. */
const travelThreshold = 24
/** Near the top of the page the bars always show: the chapter's header sits under them. */
const topSlack = 8
/**
 * How far below the window the text's end may go before the shown bottom bar may hide again, about the bar's own height:
 * a finger rocking at the end would otherwise fold and unfold it.
 */
const textEndSlack = 80
/** How long after the reader's last touch, wheel or key a scroll still counts as theirs (a fling keeps going). */
const userScrollWindowMs = 1500

export interface BarsOnScroll {
  isHeaderHidden: boolean
  isBottomBarHidden: boolean
  /** How far the page went the latest way it scrolled, down positive. */
  travel: number
}

export const barsShown: BarsOnScroll = { isHeaderHidden: false, isBottomBarHidden: false, travel: 0 }

function isAtTextEnd(bars: BarsOnScroll, textEndBelow: number): boolean {
  return textEndBelow <= (bars.isBottomBarHidden ? 0 : textEndSlack)
}

/**
 * The bars after a scroll that isn't the reader's: only the text's end, textEndBelow the window's bottom, brings the
 * bottom one back.
 */
export function showBottomBarAtTextEnd(bars: BarsOnScroll, textEndBelow: number): BarsOnScroll {
  return isAtTextEnd(bars, textEndBelow) ? showBottomBar(bars) : bars
}

function showBottomBar(bars: BarsOnScroll): BarsOnScroll {
  return bars.isBottomBarHidden ? { ...bars, isBottomBarHidden: false } : bars
}

/**
 * The bars after the page scrolled from oldOffset to newOffset, both from the top of the page, which left the text's end
 * textEndBelow the window's bottom (negative above it, infinite for a text with no end to act on). While the text's end is
 * on the screen the bottom bar shows whichever way the page goes, and leaving the end upwards keeps it.
 */
export function scrollBars(
  bars: BarsOnScroll,
  oldOffset: number,
  newOffset: number,
  textEndBelow: number,
): BarsOnScroll {
  if (newOffset <= topSlack) return barsShown
  const scrolled = followScroll(bars, newOffset - oldOffset)
  return isAtTextEnd(bars, textEndBelow) ? showBottomBar(scrolled) : scrolled
}

function followScroll(bars: BarsOnScroll, delta: number): BarsOnScroll {
  if (delta === 0) return bars
  // Why: a turn of direction starts counting again, so the bars answer the latest way the reader went.
  const travel = (delta > 0) === (bars.travel > 0) ? bars.travel + delta : delta
  if (travel > travelThreshold) return { isHeaderHidden: true, isBottomBarHidden: true, travel }
  if (travel < -travelThreshold) return { isHeaderHidden: false, isBottomBarHidden: false, travel }
  return { ...bars, travel }
}

/*
 * Why: measured against the window, not the bottom bar's top: the bar coming back or folding away then never changes the
 * answer, so it can't flicker at the end.
 */
function distanceBelowWindow(elementId: string | null): number {
  const element = elementId === null ? null : document.getElementById(elementId)
  return element ? element.getBoundingClientRect().bottom - window.innerHeight : Number.POSITIVE_INFINITY
}

/**
 * Which of the reader's bars are slid away, following the window's scroll while enabled. Reaching the top shows them,
 * and reaching the end of the text (the end of the element textEndId names, null where the text has no end to act on)
 * shows the bottom one, however the page got there; otherwise only the reader's own scroll moves them: listening following its verse or a
 * chapter added above the text scrolls the page with no touch, wheel or key before it.
 */
export function useBarsOnScroll(isEnabled: boolean, textEndId: string | null): BarsOnScroll {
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
      const textEndBelow = distanceBelowWindow(textEndId)
      if (isResize || performance.now() - lastUserInputAt > userScrollWindowMs) {
        setBars((current) => showBottomBarAtTextEnd(current, textEndBelow))
        return
      }
      setBars((current) => scrollBars(current, oldOffset, offset, textEndBelow))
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
  }, [isEnabled, textEndId])
  return isEnabled ? bars : barsShown
}
