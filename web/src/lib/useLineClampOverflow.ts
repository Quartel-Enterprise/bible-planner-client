import { useLayoutEffect, useState, type RefObject } from 'react'

/**
 * Whether the text in `ref` is longer than its line clamp lets it show. It is measured only while `isClamped`, and
 * again whenever the clamp comes back, `text` changes or the element's size changes, so an expanded text keeps the
 * answer it had when it was cut.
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
    if (typeof ResizeObserver === 'undefined') return
    const observer = new ResizeObserver(measure)
    observer.observe(element)
    return () => {
      observer.disconnect()
    }
  }, [ref, isClamped, text])

  return hasOverflow
}
