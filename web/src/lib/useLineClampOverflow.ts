import { useLayoutEffect, useState, type RefObject } from 'react'

/**
 * Whether the text in `ref` is longer than its line clamp lets it show. It is measured only while `isClamped`, and
 * again whenever the clamp comes back, `text` changes, the element's size changes or the web fonts finish loading (a
 * font swap can reflow the text inside a box of the same height), so an expanded text keeps the answer it had when it
 * was cut.
 */
export function useLineClampOverflow(ref: RefObject<HTMLElement | null>, isClamped: boolean, text: string | null) {
  const [hasOverflow, setHasOverflow] = useState(false)

  useLayoutEffect(() => {
    const element = ref.current
    if (!element || !isClamped) return
    const measure = () => {
      setHasOverflow(element.scrollHeight > element.clientHeight + 1)
    }
    measure()
    // Why: jsdom has neither, and an old browser may lack either one.
    const fonts = typeof document.fonts === 'undefined' ? undefined : document.fonts
    fonts?.addEventListener('loadingdone', measure)
    const observer = typeof ResizeObserver === 'undefined' ? undefined : new ResizeObserver(measure)
    observer?.observe(element)
    return () => {
      fonts?.removeEventListener('loadingdone', measure)
      observer?.disconnect()
    }
  }, [ref, isClamped, text])

  return hasOverflow
}
