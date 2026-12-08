import { useCallback, useState } from 'react'

/** The width of the books' own container from which the grids fit as many cards as they can: Tailwind's @books. */
const WIDE_BOOKS_REM = 37.5

/**
 * Whether the books have a wide screen's room, measured on their container, as its CSS queries do: a book open beside
 * them leaves a narrow column inside a wide window. False where ResizeObserver is missing (jsdom).
 */
export function useIsWideBooks(): [(element: HTMLElement | null) => (() => void) | undefined, boolean] {
  const [isWide, setIsWide] = useState(false)
  const ref = useCallback((element: HTMLElement | null) => {
    if (!element || typeof ResizeObserver === 'undefined') return undefined
    // Why: read once, not on every frame of a window being dragged.
    const rem = Number.parseFloat(getComputedStyle(document.documentElement).fontSize) || 16
    const observer = new ResizeObserver(([entry]) => {
      if (entry) setIsWide(entry.contentRect.width >= WIDE_BOOKS_REM * rem)
    })
    observer.observe(element)
    return () => {
      observer.disconnect()
    }
  }, [])
  return [ref, isWide]
}
