import { useEffect, useState, type RefObject } from 'react'

interface Options {
  /** How far around the window still counts, as IntersectionObserver's rootMargin: "100% 0px" is a window above and below. */
  margin?: string
  /**
   * Keeps the last answer while the element isn't laid out, as on a screen under another one, so what it loaded is still
   * there on the way back.
   */
  isKeptWhileHidden?: boolean
}

/**
 * Whether an element is in the window, or near it, following it as the page scrolls. True where there is no
 * IntersectionObserver to tell (jsdom, an old browser).
 */
export function useIsNearScreen(
  ref: RefObject<Element | null>,
  { margin = '0px', isKeptWhileHidden = false }: Options = {},
): boolean {
  const [isNear, setIsNear] = useState(() => typeof IntersectionObserver === 'undefined')
  useEffect(() => {
    const element = ref.current
    if (!element || typeof IntersectionObserver === 'undefined') return
    const observer = new IntersectionObserver(
      (entries) => {
        const entry = entries.at(-1)
        if (!entry) return
        const isHidden = entry.boundingClientRect.width === 0 && entry.boundingClientRect.height === 0
        if (isHidden && isKeptWhileHidden) return
        setIsNear(entry.isIntersecting)
      },
      { rootMargin: margin },
    )
    observer.observe(element)
    return () => {
      observer.disconnect()
    }
  }, [ref, margin, isKeptWhileHidden])
  return isNear
}
