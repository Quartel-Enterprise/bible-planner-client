import { useLayoutEffect, useState, type RefObject } from 'react'

/** The free room beside the text, in pixels, from which the notes go in a margin there instead of behind a mark. */
export const MIN_FREE_ROOM = 220
/** What stays empty of that room: the margin's distance to the text and to the pane's edge. */
const MARGIN_SPACING = 40
/** Wider, a note's lines would be longer than they need. */
const MAX_WIDTH = 280

/** How wide the notes' margin is in a free room, 0 when it doesn't fit. */
export function marginWidth(freeRoom: number): number {
  return freeRoom >= MIN_FREE_ROOM ? Math.min(MAX_WIDTH, Math.floor(freeRoom - MARGIN_SPACING)) : 0
}

function freeRoomBeside(text: HTMLElement, container: HTMLElement): number {
  const textStyle = getComputedStyle(text)
  const containerStyle = getComputedStyle(container)
  return (
    container.getBoundingClientRect().right -
    parseFloat(containerStyle.paddingRight || '0') -
    (text.getBoundingClientRect().right - parseFloat(textStyle.paddingRight || '0'))
  )
}

/*
 * Why: the room depends on the window, the open or folded navigation and whatever else takes the text's side, so it is
 * measured between the text and what holds it rather than guessed from the window's width.
 */
/** How wide the notes' margin beside the text is, 0 while there is no room for one. */
export function useMarginWidth(textRef: RefObject<HTMLElement | null>): number {
  const [width, setWidth] = useState(0)
  useLayoutEffect(() => {
    const text = textRef.current
    const container = text?.parentElement
    if (!text || !container || typeof ResizeObserver !== 'function') return
    const measure = () => {
      // Why: hidden under another screen it measures nothing, and coming back would draw every margin again.
      if (container.offsetWidth > 0) setWidth(marginWidth(freeRoomBeside(text, container)))
    }
    measure()
    const observer = new ResizeObserver(measure)
    observer.observe(container)
    observer.observe(text)
    return () => {
      observer.disconnect()
    }
  }, [textRef])
  return width
}
